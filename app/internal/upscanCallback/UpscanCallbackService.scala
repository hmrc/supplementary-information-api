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

import api.controllers.RequestContext
import api.models.errors.*
import api.models.outcomes.ResponseWrapper
import api.services.{BaseService, ServiceOutcome}
import internal.upscanCallback.model.{UpscanCallbackNotification, UpscanCallbackRequestData}

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}
import scala.util.{Failure, Success}

@Singleton
class UpscanCallbackService @Inject() (connector: UpscanCallbackConnector, repository: UpscanCallbackWorkItemRepository) extends BaseService {

  private val notFoundErrorCode     = "5010"
  private val govTestScenarioHeader = "Gov-Test-Scenario"

  def handleCallback(request: UpscanCallbackRequestData)(implicit ctx: RequestContext, ec: ExecutionContext): Future[ServiceOutcome[Unit]] = {
    val reference = request.body.reference

    connector
      .handleCallback(request)
      .transformWith({
        case Success(Right(outcome)) => Future.successful(Right(outcome))
        case Success(Left(ResponseWrapper(correlationId, DownstreamErrors(errors)))) if errors.exists(_.code == notFoundErrorCode) =>
          logger.warn(s"[UpscanCallbackService] A metadata record was not found in ITSD with reference $reference")
          Future.successful(Right(ResponseWrapper(correlationId, ())))
        case Success(Left(error)) => addRequestToWorkItem(error.correlationId, request, error.responseData.toString)
        case Failure(exception)   => addRequestToWorkItem(ctx.correlationId, request, exception.getMessage)
      })
  }

  private def addRequestToWorkItem(correlationId: String, request: UpscanCallbackRequestData, errorDetails: String)(implicit
      ctx: RequestContext,
      ec: ExecutionContext): Future[ServiceOutcome[Unit]] = {

    val reference       = request.body.reference
    val govTestScenario = ctx.hc.otherHeaders.collectFirst { case (name, value) if name.equalsIgnoreCase(govTestScenarioHeader) => value }

    logger.warn(
      s"[UpscanCallbackService] A notification has failed to be sent to ITSD and is being added to the Work Item Repository with reference $reference and error: $errorDetails")

    repository
      .save(UpscanCallbackNotification(request.body, govTestScenario))
      .map(_ => Right(ResponseWrapper(correlationId, ())))
      .recover { case e =>
        logger.error(
          s"[UpscanCallbackService] A notification has failed to be saved to the Work Item Repository with reference $reference and error: ${e.getMessage}")
        Left(ErrorWrapper(correlationId, InternalError))
      }
  }

}
