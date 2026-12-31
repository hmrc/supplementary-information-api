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

import api.models.domain.{Nino, TaxYear}
import api.models.errors.*
import api.models.outcomes.ResponseWrapper
import api.services.ServiceSpec
import v1.updateSupplementaryDocumentSelection.UpdateSupplementaryDocumentSelectionFixtures.{requestBodyModel, responseBodyModel}
import v1.updateSupplementaryDocumentSelection.model.request.UpdateSupplementaryDocumentSelectionRequestData
import v1.updateSupplementaryDocumentSelection.model.response.UpdateSupplementaryDocumentSelectionResponse

import scala.concurrent.Future

class UpdateSupplementaryDocumentSelectionServiceSpec extends ServiceSpec {

  val requestData: UpdateSupplementaryDocumentSelectionRequestData = UpdateSupplementaryDocumentSelectionRequestData(
    Nino("AA123456A"),
    TaxYear.fromMtd("2026-27"),
    requestBodyModel
  )

  "UpdateSupplementaryDocumentSelectionService" should {
    "return a success response" in new Test {
      val outcome: Right[Nothing, ResponseWrapper[UpdateSupplementaryDocumentSelectionResponse]] =
        Right(ResponseWrapper(correlationId, responseBodyModel))
      MockUpdateSupplementaryDocumentSelectionConnector
        .updateSupplementaryDocumentSelection(requestData)
        .returns(Future.successful(outcome))
      await(service.updateSupplementaryDocumentSelection(requestData)) shouldBe outcome
    }

    "map errors according to spec" when {
      def serviceError(downStreamErrorCode: String, error: MtdError): Unit =
        s"a $downStreamErrorCode error is returned from the service" in new Test {
          MockUpdateSupplementaryDocumentSelectionConnector
            .updateSupplementaryDocumentSelection(requestData)
            .returns(
              Future.successful(Left(ResponseWrapper(correlationId, DownstreamErrors.single(DownstreamErrorCode(downStreamErrorCode)))))
            )

          await(service.updateSupplementaryDocumentSelection(requestData)) shouldBe Left(ErrorWrapper(correlationId, error))
        }

      val errorMap = List(
        "1215" -> NinoFormatError,
        "1117" -> TaxYearFormatError,
        "4200" -> RuleOutsideAmendmentWindowError,
        "1298" -> RuleMaxDocumentsExceededError,
        "1299" -> RuleDuplicateDocumentIdError,
        "1216" -> InternalError,
        "1000" -> InternalError,
        "1099" -> InternalError
      )

      errorMap.foreach(args => serviceError.tupled(args))
    }
  }

  trait Test extends MockUpdateSupplementaryDocumentSelectionConnector {
    val service = new UpdateSupplementaryDocumentSelectionService(mockConnector)
  }

}
