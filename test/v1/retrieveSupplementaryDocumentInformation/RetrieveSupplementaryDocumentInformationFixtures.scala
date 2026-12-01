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

package v1.retrieveSupplementaryDocumentInformation

import api.models.domain.Timestamp
import play.api.libs.json.{JsValue, Json}
import v1.retrieveSupplementaryDocumentInformation.model.response.{Document, DocumentStatus, RetrieveSupplementaryDocumentInformationResponse}

object RetrieveSupplementaryDocumentInformationFixtures {

  val requestedDocument: Document = Document(
    documentId = "31b3a1ed-46fd-4748-9902-6c29f3284dc1",
    documentName = None,
    selected = None,
    selectionTimestamp = None,
    status = DocumentStatus.requested,
    uploadTimestamp = Timestamp("2026-12-25T14:10:00.000Z")
  )

  val failedDocument: Document = Document(
    documentId = "7b2dcadb-a002-41e6-addd-a798be95fb31",
    documentName = None,
    selected = None,
    selectionTimestamp = None,
    status = DocumentStatus.failed,
    uploadTimestamp = Timestamp("2026-12-26T14:10:00.000Z")
  )

  val requestedDocumentWithName: Document = Document(
    documentId = "6f0e5a69-c121-4b3d-9aa2-ce65da88cf0f",
    documentName = Some("my-document.pdf"),
    selected = None,
    selectionTimestamp = None,
    status = DocumentStatus.requested,
    uploadTimestamp = Timestamp("2026-10-26T14:10:00.813Z")
  )

  val selectedDocument: Document = Document(
    documentId = "816195a3-4e03-4546-9ad6-9a3146e34c98",
    documentName = Some("my-supporting-document.pdf"),
    selected = Some(true),
    selectionTimestamp = Some(Timestamp("2026-10-26T14:36:39.813Z")),
    status = DocumentStatus.success,
    uploadTimestamp = Timestamp("2026-10-29T14:36:39.813Z")
  )

  val deselectedDocument: Document = Document(
    documentId = "a97c2af3-cbf6-468d-8dd3-ad877e2e22da",
    documentName = Some("my-second-supporting-document.pdf"),
    selected = Some(false),
    selectionTimestamp = Some(Timestamp("2026-09-26T14:36:39.813Z")),
    status = DocumentStatus.success,
    uploadTimestamp = Timestamp("2026-09-29T14:36:39.813Z")
  )

  val responseModel: RetrieveSupplementaryDocumentInformationResponse =
    RetrieveSupplementaryDocumentInformationResponse(
      documents = List(requestedDocument, failedDocument, requestedDocumentWithName, selectedDocument, deselectedDocument)
    )

  val downstreamResponseJson: JsValue = Json.parse(
    """
      |[
      |  {
      |    "fileId": "31b3a1ed-46fd-4748-9902-6c29f3284dc1",
      |    "status": "requested",
      |    "uploadTimestamp": "2026-12-25T14:10:00.000Z",
      |    "uploadedBy": "individual"
      |  },
      |  {
      |    "fileId": "7b2dcadb-a002-41e6-addd-a798be95fb31",
      |    "status": "failed",
      |    "uploadTimestamp": "2026-12-26T14:10:00.000Z",
      |    "uploadedBy": "agent"
      |  },
      |  {
      |    "fileId": "6f0e5a69-c121-4b3d-9aa2-ce65da88cf0f",
      |    "fileName": "my-document.pdf",
      |    "fileSize": 10,
      |    "scanId": "https://bucketName.s3.eu-west-2.amazonaws.com?1235676",
      |    "status": "requested",
      |    "uploadTimestamp": "2026-10-26T14:10:00.813Z",
      |    "uploadedBy": "individual"
      |  },
      |  {
      |    "fileId": "816195a3-4e03-4546-9ad6-9a3146e34c98",
      |    "fileName": "my-supporting-document.pdf",
      |    "fileSize": 5,
      |    "scanId": "https://bucketName.s3.eu-west-2.amazonaws.com?7865432",
      |    "selected": true,
      |    "selectionTimestamp": "2026-10-26T14:36:39.813Z",
      |    "status": "success",
      |    "storeId": "sx29837f48",
      |    "storedName": "my-supporting-document",
      |    "uploadTimestamp": "2026-10-29T14:36:39.813Z",
      |    "uploadedBy": "agent"
      |  },
      |  {
      |    "fileId": "a97c2af3-cbf6-468d-8dd3-ad877e2e22da",
      |    "fileName": "my-second-supporting-document.pdf",
      |    "fileSize": 5,
      |    "scanId": "https://bucketName.s3.eu-west-2.amazonaws.com?2344865",
      |    "selected": false,
      |    "selectionTimestamp": "2026-09-26T14:36:39.813Z",
      |    "status": "success",
      |    "storeId": "sx12345f67",
      |    "storedName": "my-second-supporting-document",
      |    "uploadTimestamp": "2026-09-29T14:36:39.813Z",
      |    "uploadedBy": "individual"
      |  }
      |]
    """.stripMargin
  )

  val mtdResponseJson: JsValue = Json.parse(
    """
      |{
      |  "documents": [
      |    {
      |      "documentId": "31b3a1ed-46fd-4748-9902-6c29f3284dc1",
      |      "status": "requested",
      |      "uploadTimestamp": "2026-12-25T14:10:00.000Z"
      |    },
      |    {
      |      "documentId": "7b2dcadb-a002-41e6-addd-a798be95fb31",
      |      "status": "failed",
      |      "uploadTimestamp": "2026-12-26T14:10:00.000Z"
      |    },
      |    {
      |      "documentId": "6f0e5a69-c121-4b3d-9aa2-ce65da88cf0f",
      |      "documentName": "my-document.pdf",
      |      "status": "requested",
      |      "uploadTimestamp": "2026-10-26T14:10:00.813Z"
      |    },
      |    {
      |      "documentId": "816195a3-4e03-4546-9ad6-9a3146e34c98",
      |      "documentName": "my-supporting-document.pdf",
      |      "selected": true,
      |      "selectionTimestamp": "2026-10-26T14:36:39.813Z",
      |      "status": "success",
      |      "uploadTimestamp": "2026-10-29T14:36:39.813Z"
      |    },
      |    {
      |      "documentId": "a97c2af3-cbf6-468d-8dd3-ad877e2e22da",
      |      "documentName": "my-second-supporting-document.pdf",
      |      "selected": false,
      |      "selectionTimestamp": "2026-09-26T14:36:39.813Z",
      |      "status": "success",
      |      "uploadTimestamp": "2026-09-29T14:36:39.813Z"
      |    }
      |  ]
      |}
    """.stripMargin
  )

}
