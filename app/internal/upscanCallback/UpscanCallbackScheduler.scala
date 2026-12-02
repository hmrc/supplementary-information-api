/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package internal.upscanCallback

import api.config.AppConfig
import api.models.errors.DownstreamErrors
import api.models.outcomes.ResponseWrapper
import api.utils.{IdGenerator, Logging}
import internal.upscanCallback.model.{UpscanCallbackRequestBody, UpscanCallbackRequestData}
import org.apache.pekko.actor.{ActorSystem, Cancellable}
import play.api.inject.ApplicationLifecycle
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.mongo.workitem.ProcessingStatus.{Failed, PermanentlyFailed}
import uk.gov.hmrc.mongo.workitem.WorkItem

import java.time.Instant
import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}
import scala.util.{Failure, Success}

@Singleton
class UpscanCallbackScheduler @Inject() (actorSystem: ActorSystem,
                                         appConfig: AppConfig,
                                         repository: UpscanCallbackWorkItemRepository,
                                         connector: UpscanCallbackConnector,
                                         idGenerator: IdGenerator,
                                         applicationLifecycle: ApplicationLifecycle)(implicit ec: ExecutionContext)
    extends Logging {

  private def pullOutstandingWorkItem(): Future[Unit] = {
    val now: Instant = Instant.now()

    repository.pullOutstanding(failedBefore = now.minus(appConfig.workItemFailedRetryAfter), availableBefore = now).flatMap {
      case None =>
        logger.info(s"[UpscanCallbackScheduler] No work items to process...")
        Future.unit
      case Some(workItem) =>
        logger.warn(s"[UpscanCallbackScheduler] Found work item with reference ${workItem.item.reference}")
        processOutstandingWorkItem(workItem, now).map(_ => ())
    }
  }

  private def processOutstandingWorkItem(workItem: WorkItem[UpscanCallbackRequestBody], now: Instant): Future[Boolean] = {
    implicit val correlationId: String = idGenerator.generateCorrelationId
    implicit val hc: HeaderCarrier     = HeaderCarrier()

    val notFoundErrorCode = "5010"

    if (workItem.receivedAt.isBefore(now.minus(appConfig.workItemPermanentlyFailedAfter)))
      logger.warn(s"[UpscanCallbackScheduler] Work item with reference ${workItem.item.reference} has permanently failed.")
      repository.markAs(workItem.id, PermanentlyFailed)
    else
      connector
        .handleCallback(UpscanCallbackRequestData(workItem.item))
        .transformWith({
          case Success(Right(_)) =>
            logger.info(
              s"[UpscanCallbackScheduler] A work item notification with reference ${workItem.item.reference} has been successfully processed.")
            repository.completeAndDelete(workItem.id)
          case Success(Left(ResponseWrapper(correlationId, DownstreamErrors(error :: Nil)))) if error.code == notFoundErrorCode =>
            logger.warn(
              s"[UpscanCallbackScheduler] A work item notification with reference ${workItem.item.reference} has failed to be sent to ITSD as no Metadata Record was found"
            )
            repository.markAs(workItem.id, PermanentlyFailed)
          case Success(Left(error)) =>
            logger.warn(
              s"[UpscanCallbackScheduler] A work item notification with reference ${workItem.item.reference} has failed to be sent to ITSD with error: ${error.responseData}")
            repository.markAs(workItem.id, Failed)
          case Failure(exception) =>
            logger.warn(
              s"[UpscanCallbackScheduler] A work item notification with reference ${workItem.item.reference} has failed to be sent to ITSD with exception: $exception")
            repository.markAs(workItem.id, Failed)
        })
  }

  private val scheduledTask: Runnable = new Runnable() {
    override def run(): Unit = pullOutstandingWorkItem()
  }

  private val scheduledJob: Cancellable =
    actorSystem.scheduler.scheduleWithFixedDelay(initialDelay = appConfig.schedulerInitialDelay, delay = appConfig.schedulerDelay)(scheduledTask)

  applicationLifecycle.addStopHook { () =>
    logger.info(
      "[UpscanCallbackScheduler] Application shutting down. Waiting for ongoing tasks to complete " +
        "and cancelling scheduled job...")
    scheduledJob.cancel()
    Future.unit
  }

}
