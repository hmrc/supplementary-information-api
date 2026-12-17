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
import api.connectors.DownstreamOutcome
import api.models.errors.{DownstreamErrorCode, DownstreamErrors}
import api.models.outcomes.ResponseWrapper
import api.utils.{IdGenerator, UnitSpec}
import internal.upscanCallback.UpscanCallbackFixtures.successRequestBody
import internal.upscanCallback.model.{UpscanCallbackNotification, UpscanCallbackRequestData}
import org.apache.pekko.actor.ActorSystem
import org.scalatest.BeforeAndAfterAll
import play.api.Configuration
import play.api.inject.DefaultApplicationLifecycle
import uk.gov.hmrc.mongo.workitem.ProcessingStatus.{Failed, PermanentlyFailed}
import uk.gov.hmrc.play.bootstrap.config.ServicesConfig

import java.time.Instant
import java.time.temporal.ChronoUnit
import scala.concurrent.{ExecutionContext, Future}

class UpscanCallbackSchedulerSpec extends UnitSpec with BeforeAndAfterAll {

  private implicit val ec: ExecutionContext = ExecutionContext.global

  private val actorSystem: ActorSystem = ActorSystem("UpscanCallbackSchedulerSpec")

  // Long delays so the real scheduled job never fires during the test - we call processNextWorkItem() ourselves
  private val configuration: Configuration = Configuration(
    "upscan-callback.scheduler.initial-delay"            -> "1 hour",
    "upscan-callback.scheduler.delay"                    -> "1 hour",
    "upscan-callback.work-item.in-progress-retry-after"  -> "10 minutes",
    "upscan-callback.work-item.process-after"            -> "300 seconds",
    "upscan-callback.work-item.failed-retry-after"       -> "300 seconds",
    "upscan-callback.work-item.permanently-failed-after" -> "6 hours"
  )

  private val appConfig = new AppConfig(new ServicesConfig(configuration), configuration)

  private val notification = UpscanCallbackNotification(successRequestBody, govTestScenario = None)
  private val requestData  = UpscanCallbackRequestData(successRequestBody)

  override def afterAll(): Unit = {
    actorSystem.terminate()
    super.afterAll()
  }

  private def downstreamError(code: String): Future[DownstreamOutcome[Unit]] =
    Future.successful(Left(ResponseWrapper("correlationId", DownstreamErrors.single(DownstreamErrorCode(code)))))

  "UpscanCallbackScheduler" when {

    "there are no work items" should {
      "do nothing" in new Test {
        MockUpscanCallbackWorkItemRepository.pullOutstanding().returns(Future.successful(None))

        await(scheduler.processNextWorkItem())
      }
    }

    "ITSD returns a success response" should {
      "complete and delete the work item" in new Test {
        private val workItem = workItemFor(notification)

        MockUpscanCallbackWorkItemRepository.pullOutstanding().returns(Future.successful(Some(workItem)))
        MockUpscanCallbackConnector.handleCallback(requestData).returns(Future.successful(Right(ResponseWrapper("correlationId", ()))))
        MockUpscanCallbackWorkItemRepository.completeAndDelete(workItem.id).returns(Future.successful(true))

        await(scheduler.processNextWorkItem())
      }
    }

    "ITSD returns a 5010 (record not found) error" should {
      "mark the work item as permanently failed" in new Test {
        private val workItem = workItemFor(notification)

        MockUpscanCallbackWorkItemRepository.pullOutstanding().returns(Future.successful(Some(workItem)))
        MockUpscanCallbackConnector.handleCallback(requestData).returns(downstreamError("5010"))
        MockUpscanCallbackWorkItemRepository.markAs(workItem.id, PermanentlyFailed).returns(Future.successful(true))

        await(scheduler.processNextWorkItem())
      }
    }

    "ITSD returns any other error" should {
      List("1000", "1289", "SERVER_ERROR", "SERVICE_UNAVAILABLE").foreach { code =>
        s"mark the work item as failed so it is retried for a $code error" in new Test {
          private val workItem = workItemFor(notification)
          MockUpscanCallbackWorkItemRepository.pullOutstanding().returns(Future.successful(Some(workItem)))
          MockUpscanCallbackConnector.handleCallback(requestData).returns(downstreamError(code))
          MockUpscanCallbackWorkItemRepository.markAs(workItem.id, Failed).returns(Future.successful(true))
          await(scheduler.processNextWorkItem())
        }
      }
    }

    "the connector call fails with an exception" should {
      "mark the work item as failed so it is retried" in new Test {
        private val workItem = workItemFor(notification)

        MockUpscanCallbackWorkItemRepository.pullOutstanding().returns(Future.successful(Some(workItem)))
        MockUpscanCallbackConnector.handleCallback(requestData).returns(Future.failed(new RuntimeException("Gateway Timeout")))
        MockUpscanCallbackWorkItemRepository.markAs(workItem.id, Failed).returns(Future.successful(true))

        await(scheduler.processNextWorkItem())
      }
    }

    "the work item is older than six hours" should {
      "mark it as permanently failed without calling ITSD" in new Test {
        private val workItem = workItemFor(notification, receivedAt = Instant.now().minus(7, ChronoUnit.HOURS))

        MockUpscanCallbackWorkItemRepository.pullOutstanding().returns(Future.successful(Some(workItem)))
        MockUpscanCallbackWorkItemRepository.markAs(workItem.id, PermanentlyFailed).returns(Future.successful(true))

        await(scheduler.processNextWorkItem())
      }
    }

    "the work item has a Gov-Test-Scenario header" should {
      "send the header to ITSD" in new Test {
        private val workItem = workItemFor(notification.copy(govTestScenario = Some("SOME_SCENARIO")))

        MockUpscanCallbackWorkItemRepository.pullOutstanding().returns(Future.successful(Some(workItem)))

        MockUpscanCallbackConnector
          .handleCallbackWithGovTestScenario(requestData, "SOME_SCENARIO")
          .returns(Future.successful(Right(ResponseWrapper("correlationId", ()))))

        MockUpscanCallbackWorkItemRepository.completeAndDelete(workItem.id).returns(Future.successful(true))

        await(scheduler.processNextWorkItem())
      }
    }
  }

  trait Test extends MockUpscanCallbackConnector with MockUpscanCallbackWorkItemRepository {

    val scheduler = new UpscanCallbackScheduler(
      actorSystem,
      appConfig,
      mockUpscanCallbackWorkItemRepository,
      mockUpscanCallbackConnector,
      new IdGenerator,
      new DefaultApplicationLifecycle
    )

  }

}
