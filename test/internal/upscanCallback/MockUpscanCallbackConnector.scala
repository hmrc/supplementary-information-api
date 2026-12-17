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

import api.connectors.DownstreamOutcome
import internal.upscanCallback.model.UpscanCallbackRequestData
import org.scalamock.handlers.CallHandler
import org.scalamock.scalatest.MockFactory
import org.scalatest.TestSuite
import uk.gov.hmrc.http.HeaderCarrier

import java.time.Clock
import scala.concurrent.{ExecutionContext, Future}

class MockUpscanCallbackConnector extends TestSuite with MockFactory {

  val mockUpscanCallbackConnector: UpscanCallbackConnector = mock[UpscanCallbackConnector]

  object MockUpscanCallbackConnector {

    def handleCallback(upscanCallbackRequestData: UpscanCallbackRequestData): CallHandler[Future[DownstreamOutcome[Unit]]] = {
      (mockUpscanCallbackConnector
        .handleCallback(_: UpscanCallbackRequestData)(_: HeaderCarrier, _: ExecutionContext, _: String, _: Clock))
        .expects(upscanCallbackRequestData, *, *, *, *)
    }

    def handleCallbackWithGovTestScenario(upscanCallbackRequestData: UpscanCallbackRequestData,
                                          govTestScenario: String): CallHandler[Future[DownstreamOutcome[Unit]]] = {
      (mockUpscanCallbackConnector
        .handleCallback(_: UpscanCallbackRequestData)(_: HeaderCarrier, _: ExecutionContext, _: String, _: Clock))
        .expects(where { (request: UpscanCallbackRequestData, hc: HeaderCarrier, _: ExecutionContext, _: String, _: Clock) =>
          request == upscanCallbackRequestData && hc.otherHeaders.contains("Gov-Test-Scenario" -> govTestScenario)
        })
    }

  }

}
