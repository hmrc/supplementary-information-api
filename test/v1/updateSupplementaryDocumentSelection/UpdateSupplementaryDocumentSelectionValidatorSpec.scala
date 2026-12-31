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

import api.config.MockAppConfig
import api.models.domain.{Nino, TaxYear}
import api.models.errors.*
import api.models.utils.JsonErrorValidators
import api.utils.UnitSpec
import play.api.libs.json.*
import v1.updateSupplementaryDocumentSelection.UpdateSupplementaryDocumentSelectionFixtures.*
import v1.updateSupplementaryDocumentSelection.model.request.UpdateSupplementaryDocumentSelectionRequestData

class UpdateSupplementaryDocumentSelectionValidatorSpec extends UnitSpec with JsonErrorValidators with MockAppConfig {

  private trait Test {

    MockedAppConfig.minimumTaxYear.returns(2027).anyNumberOfTimes()

  }

  private implicit val correlationId: String = "someCorrelationId"

  private val validNino    = "AA123456A"
  private val validTaxYear = "2026-27"

  private val parsedNino    = Nino(validNino)
  private val parsedTaxYear = TaxYear.fromMtd(validTaxYear)

  private def validate(nino: String = validNino, taxYear: String = validTaxYear, body: JsValue = mtdRequestBodyJson) =
    new UpdateSupplementaryDocumentSelectionValidator(nino, taxYear, body).validateAndWrapResult()

  private def error(mtdError: MtdError) = Left(ErrorWrapper(correlationId, mtdError))

  "UpdateSupplementaryDocumentSelectionValidator" should {
    "return the parsed object" when {
      "a valid request is supplied" in new Test {
        validate(validNino, validTaxYear, mtdRequestBodyJson) shouldBe
          Right(
            UpdateSupplementaryDocumentSelectionRequestData(
              parsedNino,
              parsedTaxYear,
              requestBodyModel
            ))
      }
    }

    "return a NinoFormatError" when {
      "an invalid nino is supplied" in new Test {
        validate(nino = "A12344A") shouldBe error(NinoFormatError)
      }
    }

    "return RuleTaxYearNotSupportedError" when {
      "an unsupported tax year is supplied" in new Test {
        validate(taxYear = "2025-26") shouldBe error(RuleTaxYearNotSupportedError)
      }
    }

    "return TaxYearFormatError" when {
      "the tax year format is invalid" in new Test {
        validate(taxYear = "25-26") shouldBe error(TaxYearFormatError)
      }
    }

    "return RuleTaxYearRangeInvalidError" when {
      "the tax year range is invalid" in new Test {
        validate(taxYear = "2025-27") shouldBe error(RuleTaxYearRangeInvalidError)
      }
    }

    "return a RuleIncorrectOrEmptyBodyError" when {
      "an empty Json body is submitted" in new Test {
        validate(body = JsObject.empty) shouldBe error(RuleIncorrectOrEmptyBodyError)
      }

      "a non-empty JSON body is submitted without any expected fields" in new Test {
        validate(body = Json.parse("""{"field": "value"}""")) shouldBe error(RuleIncorrectOrEmptyBodyError.withPath("/documents"))
      }

      "the submitted request body has field documents with incorrect type" in new Test {
        validate(body = Json.parse("""{"documents": "value"}""")) shouldBe error(RuleIncorrectOrEmptyBodyError.withPath("/documents"))
      }

      "the submitted request body has empty documents" in new Test {
        validate(body = Json.parse("""{"documents": []}""")) shouldBe error(RuleIncorrectOrEmptyBodyError.withPath("/documents"))
      }
    }

    "return DocumentIdFormatError" when {
      "invalid document IDs are supplied" in new Test {
        validate(body = mtdRequestBodyInvalidDocumentIdJson) shouldBe error(
          DocumentIdFormatError.withPaths(Seq("/documents/1/documentId", "/documents/2/documentId")))
      }
    }

    "return RuleDuplicateDocumentId" when {
      "duplicate document IDs are supplied" in new Test {
        validate(body = mtdRequestBodyDuplicateDocumentIdJson) shouldBe error(
          RuleDuplicateDocumentIdError
            .withPaths(Seq("/documents/0/documentId", "/documents/1/documentId"))
            .copy(message = "The document ID '47d55539-7b37-4c9f-9b78-96aac5c28f27' is duplicated for multiple documents"))
      }

      "multiple different groups of duplicate document IDs are supplied" in new Test {
        validate(body = mtdRequestBodyMultipleDuplicateDocumentIdGroupsJson) shouldBe Left(
          ErrorWrapper(
            correlationId,
            BadRequestError,
            Some(Seq(
              RuleDuplicateDocumentIdError
                .withPaths(Seq("/documents/0/documentId", "/documents/1/documentId"))
                .copy(message = "The document ID '47d55539-7b37-4c9f-9b78-96aac5c28f27' is duplicated for multiple documents"),
              RuleDuplicateDocumentIdError
                .withPaths(Seq("/documents/2/documentId", "/documents/3/documentId"))
                .copy(message = "The document ID '47d55539-7b37-4c9f-9b78-96aac5c28f28' is duplicated for multiple documents")
            ))
          ))
      }
    }

  }

}
