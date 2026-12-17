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
import api.services.ServiceSpec
import internal.upscanCallback.UpscanCallbackFixtures.successRequestBody
import internal.upscanCallback.model.{UpscanCallbackNotification, UpscanCallbackRequestData}
import uk.gov.hmrc.http.HeaderCarrier

import scala.concurrent.{ExecutionContext, Future}

class UpscanCallbackServiceSpec extends ServiceSpec {

  private val requestData: UpscanCallbackRequestData = UpscanCallbackRequestData(body = successRequestBody)

  private val notification: UpscanCallbackNotification = UpscanCallbackNotification(successRequestBody, govTestScenario = None)

  private val successOutcome = Right(ResponseWrapper(correlationId, ()))

  private def downstreamError(code: String) =
    Future.successful(Left(ResponseWrapper(correlationId, DownstreamErrors.single(DownstreamErrorCode(code)))))

  "UpscanCallbackService" when {

    "ITSD returns a success response" should {
      "return a success response and not create a work item" in new Test {
        MockUpscanCallbackConnector.handleCallback(requestData).returns(Future.successful(successOutcome))

        await(service.handleCallback(requestData)).shouldBe(successOutcome)
      }
    }

    "ITSD returns a 5010 (record not found) error" should {
      "return a success response and not create a work item" in new Test {
        MockUpscanCallbackConnector.handleCallback(requestData).returns(downstreamError("5010"))

        await(service.handleCallback(requestData)).shouldBe(successOutcome)
      }
    }

    "ITSD returns multiple errors including a 5010" should {
      "return a success response and not create a work item" in new Test {
        MockUpscanCallbackConnector
          .handleCallback(requestData)
          .returns(
            Future.successful(Left(ResponseWrapper(correlationId, DownstreamErrors(List(DownstreamErrorCode("1000"), DownstreamErrorCode("5010")))))))

        await(service.handleCallback(requestData)).shouldBe(successOutcome)
      }
    }

    "ITSD returns any other error" should {
      List("1000", "1289", "SERVER_ERROR", "SERVICE_UNAVAILABLE").foreach { code =>
        s"create a work item and return a success response for a $code error" in new Test {
          MockUpscanCallbackConnector.handleCallback(requestData).returns(downstreamError(code))
          MockUpscanCallbackWorkItemRepository.save(notification).returns(Future.unit)

          await(service.handleCallback(requestData)).shouldBe(successOutcome)
        }
      }
    }

    "the connector call fails with an exception" should {
      "create a work item and return a success response" in new Test {
        MockUpscanCallbackConnector.handleCallback(requestData).returns(Future.failed(new RuntimeException("Gateway Timeout")))
        MockUpscanCallbackWorkItemRepository.save(notification).returns(Future.unit)

        await(service.handleCallback(requestData)).shouldBe(successOutcome)
      }
    }

    "saving the work item fails" should {
      "return an InternalError" in new Test {
        MockUpscanCallbackConnector.handleCallback(requestData).returns(Future.failed(new RuntimeException("Gateway Timeout")))
        MockUpscanCallbackWorkItemRepository.save(notification).returns(Future.failed(new RuntimeException("Mongo down")))

        await(service.handleCallback(requestData)).shouldBe(Left(ErrorWrapper(correlationId, InternalError)))
      }
    }

    "a Gov-Test-Scenario header is supplied" should {
      "save the header with the work item" in new Test {
        private val scenario = "SOME_SCENARIO"

        private val headerCtx: RequestContext =
          implicitly[RequestContext].copy(hc = HeaderCarrier(otherHeaders = Seq("Gov-Test-Scenario" -> scenario)))

        private val notificationWithHeader = notification.copy(govTestScenario = Some(scenario))

        MockUpscanCallbackConnector.handleCallback(requestData).returns(Future.failed(new RuntimeException("Gateway Timeout")))
        MockUpscanCallbackWorkItemRepository.save(notificationWithHeader).returns(Future.unit)

        await(service.handleCallback(requestData)(headerCtx, implicitly[ExecutionContext])).shouldBe(successOutcome)
      }
    }
  }

  trait Test extends MockUpscanCallbackConnector with MockUpscanCallbackWorkItemRepository {
    val service = new UpscanCallbackService(mockUpscanCallbackConnector, mockUpscanCallbackWorkItemRepository)
  }

}
