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

import api.models.errors.RuleIncorrectOrEmptyBodyError
import api.services.DownstreamStub
import api.support.IntegrationBaseSpec
import com.github.tomakehurst.wiremock.stubbing.StubMapping
import internal.upscanCallback.UpscanCallbackFixtures.successJson
import org.mongodb.scala.model.Filters
import org.mongodb.scala.{ObservableFuture, SingleObservableFuture}
import play.api.libs.json.{JsObject, Json}
import play.api.libs.ws.DefaultBodyReadables.readableAsString
import play.api.libs.ws.JsonBodyWritables.writeableOf_JsValue
import play.api.libs.ws.{WSRequest, WSResponse}
import play.api.test.Helpers.*

class UpscanCallbackControllerISpec extends IntegrationBaseSpec {

  "Calling the upscanCallback" should {
    "return a 204 status code and does not create a work item" when {
      "ITSD returns a success response" in new Test {

        override def setupStubs(): StubMapping =
          DownstreamStub.onSuccess(method = DownstreamStub.PATCH, uri = downstreamUri, status = NO_CONTENT, body = JsObject.empty)

        val response: WSResponse = await(request().post(successJson))
        response.status shouldBe NO_CONTENT
        response.body shouldBe ""
        response.header("Content-Type") shouldBe None
        response.header("X-CorrelationId").nonEmpty shouldBe true

        workItemCount shouldBe 0
      }

      "ITSD returns a 5010 (record not found) error" in new Test {

        override def setupStubs(): StubMapping =
          DownstreamStub.onError(method = DownstreamStub.PATCH, uri = downstreamUri, errorStatus = NOT_FOUND, errorBody = errorBody("5010"))

        val response: WSResponse = await(request().post(successJson))
        response.status shouldBe NO_CONTENT
        response.body shouldBe ""

        workItemCount shouldBe 0
      }
    }

    "return a 204 status code and creates a work item" when {
      def retryableErrorTest(downstreamStatus: Int, downstreamCode: String): Unit =
        s"ITSD returns a $downstreamCode error and status $downstreamStatus" in new Test {

          override def setupStubs(): StubMapping =
            DownstreamStub.onError(
              method = DownstreamStub.PATCH,
              uri = downstreamUri,
              errorStatus = downstreamStatus,
              errorBody = errorBody(downstreamCode))

          val response: WSResponse = await(request().post(successJson))
          response.status shouldBe NO_CONTENT
          response.body shouldBe ""
          response.header("X-CorrelationId").nonEmpty shouldBe true

          workItemCount shouldBe 1
        }

      List(
        (BAD_REQUEST, "1000"),
        (BAD_REQUEST, "1289"),
        (INTERNAL_SERVER_ERROR, "SERVER_ERROR"),
        (SERVICE_UNAVAILABLE, "SERVICE_UNAVAILABLE")
      ).foreach(retryableErrorTest.tupled)

      "ITSD returns an error and a Gov-Test-Scenario header is supplied" in new Test {

        override def setupStubs(): StubMapping =
          DownstreamStub.onError(
            method = DownstreamStub.PATCH,
            uri = downstreamUri,
            errorStatus = INTERNAL_SERVER_ERROR,
            errorBody = errorBody("SERVER_ERROR"))

        val response: WSResponse = await(request().withHttpHeaders("Gov-Test-Scenario" -> "SOME_SCENARIO").post(successJson))
        response.status shouldBe NO_CONTENT

        val workItems = await(repository.collection.find().toFuture())
        workItems.size shouldBe 1
        workItems.head.item.govTestScenario shouldBe Some("SOME_SCENARIO")
      }
    }

    "return error according to spec" when {
      "validation fails with RuleIncorrectOrEmptyBodyError error" in new Test {

        val response: WSResponse = await(request().post(JsObject.empty))
        response.status shouldBe BAD_REQUEST
        response.json shouldBe Json.toJson(RuleIncorrectOrEmptyBodyError)
        response.header("Content-Type") shouldBe Some("application/json")

        workItemCount shouldBe 0
      }
    }
  }

  private trait Test {
    private val reference: String = "11370e18-6e24-453e-b45a-76d3e32ea33d"

    lazy val repository: MongoUpscanCallbackWorkItemRepository = app.injector.instanceOf[MongoUpscanCallbackWorkItemRepository]

    // Start every test with an empty work item collection
    await(repository.collection.deleteMany(Filters.empty()).toFuture())

    def workItemCount: Long = await(repository.collection.countDocuments().toFuture())

    def setupStubs(): StubMapping = StubMapping.NOT_CONFIGURED

    private def mtdUri: String = s"/upscan-callback"

    def request(): WSRequest = {
      setupStubs()

      buildRequest(mtdUri)
        .withHttpHeaders(
          (CONTENT_TYPE, "application/json")
        )
    }

    def downstreamUri: String = s"/itsd/attachment-metadata/$reference"

    def errorBody(code: String): String =
      s"""
         |[
         |  {
         |    "errorCode": "$code",
         |    "errorDescription": "downstream message"
         |  }
         |]
      """.stripMargin

  }

}
