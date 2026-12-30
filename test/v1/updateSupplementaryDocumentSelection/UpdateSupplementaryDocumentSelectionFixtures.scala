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

package v1.updateSupplementaryDocumentSelection

import play.api.libs.json.{JsValue, Json}
import v1.updateSupplementaryDocumentSelection.model.request.{UpdateSupplementaryDocumentSelectionRequestBody, Document as RequestDocument}
import v1.updateSupplementaryDocumentSelection.model.response.{UpdateSupplementaryDocumentSelectionResponse, Document as ResponseDocument}

object UpdateSupplementaryDocumentSelectionFixtures {

  val mtdRequestBodyJson: JsValue = Json.parse(
    """
      |{
      |  "documents": [
      |    {
      |      "documentId": "47d55539-7b37-4c9f-9b78-96aac5c28f27",
      |      "selected": true
      |    },
      |    {
      |      "documentId": "48f1acc6-8a21-477f-a082-e3a10fb8412f",
      |      "selected": false
      |    }
      |  ]
      |}
    """.stripMargin
  )

  val mtdRequestBodyInvalidDocumentIdJson: JsValue = Json.parse(
    """
      |{
      |  "documents": [
      |    {
      |      "documentId": "47d55539-7b37-4c9f-9b78-96aac5c28f27",
      |      "selected": true
      |    },
      |    {
      |      "documentId": "invalid-1",
      |      "selected": false
      |    },
      |    {
      |      "documentId": "invalid-2",
      |      "selected": false
      |    }
      |  ]
      |}
      """.stripMargin
  )

  val mtdRequestBodyDuplicateDocumentIdJson: JsValue = Json.parse(
    """
      |{
      |  "documents": [
      |    {
      |      "documentId": "47d55539-7b37-4c9f-9b78-96aac5c28f27",
      |      "selected": true
      |    },
      |    {
      |      "documentId": "47d55539-7b37-4c9f-9b78-96aac5c28f27",
      |      "selected": false
      |    }
      |  ]
      |}
    """.stripMargin
  )

  val mtdRequestBodyMultipleDuplicateDocumentIdGroupsJson: JsValue = Json.parse(
    """
      |{
      |  "documents": [
      |    {
      |      "documentId": "47d55539-7b37-4c9f-9b78-96aac5c28f27",
      |      "selected": true
      |    },
      |    {
      |      "documentId": "47d55539-7b37-4c9f-9b78-96aac5c28f27",
      |      "selected": false
      |    },
      |    {
      |      "documentId": "47d55539-7b37-4c9f-9b78-96aac5c28f28",
      |      "selected": true
      |    },
      |    {
      |      "documentId": "47d55539-7b37-4c9f-9b78-96aac5c28f28",
      |      "selected": false
      |    }
      |  ]
      |}
     """.stripMargin
  )

  val downstreamRequestBodyJson: JsValue = Json.parse(
    """
      |[
      |  {
      |    "fileId": "47d55539-7b37-4c9f-9b78-96aac5c28f27",
      |    "selected": true
      |  },
      |  {
      |    "fileId": "48f1acc6-8a21-477f-a082-e3a10fb8412f",
      |    "selected": false
      |  }
      |]
    """.stripMargin
  )

  val requestDocumentModelSelected = RequestDocument(
    documentId = "47d55539-7b37-4c9f-9b78-96aac5c28f27",
    selected = true
  )

  val requestDocumentModelNotSelected = RequestDocument(
    documentId = "48f1acc6-8a21-477f-a082-e3a10fb8412f",
    selected = false
  )

  val requestBodyModel: UpdateSupplementaryDocumentSelectionRequestBody =
    UpdateSupplementaryDocumentSelectionRequestBody(documents = List(requestDocumentModelSelected, requestDocumentModelNotSelected))

  val mtdResponseBodyJson: JsValue = Json.parse(
    """
      |{
      |  "documents": [
      |    {
      |      "documentId": "47d55539-7b37-4c9f-9b78-96aac5c28f27",
      |      "selectionUpdateStatus": "success"
      |    },
      |    {
      |      "documentId": "48f1acc6-8a21-477f-a082-e3a10fb8412f",
      |      "selectionUpdateStatus": "failed",
      |      "selectionUpdateFailureReason": "a failure reason"
      |    }
      |  ]
      |}
    """.stripMargin
  )

  val downstreamResponseBodyJson: JsValue = Json.parse(
    """
      |[
      |  {
      |    "fileId": "47d55539-7b37-4c9f-9b78-96aac5c28f27",
      |    "updated": true
      |  },
      |  {
      |    "fileId": "48f1acc6-8a21-477f-a082-e3a10fb8412f",
      |    "updated": false,
      |    "failedReason": "a failure reason"
      |  }
      |]
    """.stripMargin
  )

  val responseDocumentModelSuccess = ResponseDocument(
    documentId = "47d55539-7b37-4c9f-9b78-96aac5c28f27",
    selectionUpdateStatus = "success",
    selectionUpdateFailureReason = None
  )

  val responseDocumentModelFailed = ResponseDocument(
    documentId = "48f1acc6-8a21-477f-a082-e3a10fb8412f",
    selectionUpdateStatus = "failed",
    selectionUpdateFailureReason = Some("a failure reason")
  )

  val responseBodyModel: UpdateSupplementaryDocumentSelectionResponse =
    UpdateSupplementaryDocumentSelectionResponse(documents = List(responseDocumentModelSuccess, responseDocumentModelFailed))

}
