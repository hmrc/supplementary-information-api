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

package api.controllers.validators.resolvers

import api.models.domain.DocumentId
import api.models.errors.DocumentIdFormatError
import api.utils.UnitSpec
import cats.data.Validated.{Invalid, Valid}

class ResolveDocumentIdSpec extends UnitSpec {

  private val validDocumentId = "fe4440a8-13dd-4f9e-961a-f8b8c5b3872d"

  "ResolveDocumentId" should {
    "return the parsed DocumentId" when {
      "given a valid document ID" in {
        ResolveDocumentId(validDocumentId, None) shouldBe Valid(DocumentId(validDocumentId))
      }

      "given a valid document ID in an Option" in {
        ResolveDocumentId(Some(validDocumentId), None) shouldBe Valid(Some(DocumentId(validDocumentId)))
      }

      "given an empty Option" in {
        ResolveDocumentId(None, None) shouldBe Valid(None)
      }
    }

    "return a DocumentIdFormatError" when {
      "given an invalid document ID" in {
        ResolveDocumentId("not-a-uuid", None) shouldBe Invalid(List(DocumentIdFormatError))
      }

      "given an invalid document ID with a path" in {
        ResolveDocumentId("not-a-uuid", Some("/path/to/value")) shouldBe Invalid(List(DocumentIdFormatError.withPath("/path/to/value")))
      }

      "given an invalid document ID in an Option" in {
        ResolveDocumentId(Some("not-a-uuid"), None) shouldBe Invalid(List(DocumentIdFormatError))
      }

      "given an invalid document ID in an Option with a path" in {
        ResolveDocumentId(Some("not-a-uuid"), Some("/path/to/value")) shouldBe Invalid(List(DocumentIdFormatError.withPath("/path/to/value")))
      }

      "given an uppercase document ID" in {
        ResolveDocumentId(validDocumentId.toUpperCase, None) shouldBe Invalid(List(DocumentIdFormatError))
      }
    }
  }

}
