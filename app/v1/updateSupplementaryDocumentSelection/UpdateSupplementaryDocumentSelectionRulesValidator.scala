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

import api.controllers.validators.RulesValidator
import api.controllers.validators.resolvers.ResolveDocumentId
import api.models.errors.{MtdError, RuleDuplicateDocumentIdError}
import cats.data.Validated
import cats.data.Validated.Invalid
import cats.implicits.toTraverseOps
import v1.updateSupplementaryDocumentSelection.model.request.{Document, UpdateSupplementaryDocumentSelectionRequestData}

object UpdateSupplementaryDocumentSelectionRulesValidator extends RulesValidator[UpdateSupplementaryDocumentSelectionRequestData] {

  def validateBusinessRules(
      parsed: UpdateSupplementaryDocumentSelectionRequestData): Validated[Seq[MtdError], UpdateSupplementaryDocumentSelectionRequestData] = {

    validateDocuments(parsed.body.documents).onSuccess(parsed)
  }

  private def validateDocuments(documents: List[Document]): Validated[Seq[MtdError], Unit] = {
    val documentIdsZippedWithPath = documents.zipWithIndex.map({ case (document, index) => (document.documentId, s"/documents/$index/documentId") })

    val validatedDocumentIdFormats = documentIdsZippedWithPath.map({ case (id, path) => ResolveDocumentId(id, path) }).sequence

    val validatedDocumentIdDuplicates =
      documentIdsZippedWithPath
        .groupMap(_._1)(_._2)
        .collect {
          case (id, paths) if paths.size > 1 => Invalid(List(RuleDuplicateDocumentIdError.forDuplicatedIdsAndPaths(id, paths)))
        }
        .toSeq

    (validatedDocumentIdFormats +: validatedDocumentIdDuplicates).sequence.andThen(_ => valid)
  }

}
