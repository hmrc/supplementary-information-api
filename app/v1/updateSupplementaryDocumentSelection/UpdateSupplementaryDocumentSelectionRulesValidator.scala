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
import api.controllers.validators.resolvers.ResolveDocumentId.Resolver
import api.models.domain.DocumentId
import api.models.errors.{MtdError, RuleDuplicateDocumentId}
import cats.data.Validated
import cats.data.Validated.{Invalid, Valid}
import cats.implicits.toFoldableOps
import v1.updateSupplementaryDocumentSelection.model.request.UpdateSupplementaryDocumentSelectionRequestData

object UpdateSupplementaryDocumentSelectionRulesValidator extends RulesValidator[UpdateSupplementaryDocumentSelectionRequestData] {

  def validateBusinessRules(
      parsed: UpdateSupplementaryDocumentSelectionRequestData): Validated[Seq[MtdError], UpdateSupplementaryDocumentSelectionRequestData] = {

    val allDocumentIds       = parsed.body.documents.map(_.documentId)
    val duplicateDocumentIds = allDocumentIds.groupBy(identity).filter { case (_, count) => count.size > 1 }.keys.toSet

    allDocumentIds.zipWithIndex.traverse_ { case (id, index) => validateDocumentId(id, index, duplicateDocumentIds) }.onSuccess(parsed)
  }

  private def validateDocumentId(documentId: String, index: Int, duplicateDocumentIds: Set[String]): Validated[Seq[MtdError], DocumentId] = {
    val path = s"/documents/$index/documentId"

    ResolveDocumentId(documentId, Some(path)).andThen(duplicateDocumentIdResolver(duplicateDocumentIds, path))
  }

  private def duplicateDocumentIdResolver(duplicateDocumentIds: Set[String], path: String): Resolver[DocumentId, DocumentId] = value =>
    val error = RuleDuplicateDocumentId.copy(message = s"The document ID '$value' is duplicated for multiple documents", paths = Some(Seq(path)))

    if (duplicateDocumentIds.contains(value.documentId)) Invalid(List(error)) else Valid(value)

}
