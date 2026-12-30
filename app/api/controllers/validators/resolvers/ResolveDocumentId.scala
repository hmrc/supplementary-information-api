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
import api.models.errors.{DocumentIdFormatError, MtdError}
import cats.data.Validated
import cats.data.Validated.{Invalid, Valid}

import scala.util.matching.Regex

object ResolveDocumentId extends ResolverSupport {

  private val documentIdRegex: Regex = "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$".r

  private def resolver(maybePath: Option[String]): Resolver[String, DocumentId] = value =>
    if (documentIdRegex.matches(value)) Valid(DocumentId(value)) else Invalid(List(DocumentIdFormatError.maybeWithPath(maybePath)))

  def apply(value: String, maybePath: Option[String]): Validated[Seq[MtdError], DocumentId] =
    resolver(maybePath)(value)

  def apply(value: Option[String], maybePath: Option[String]): Validated[Seq[MtdError], Option[DocumentId]] =
    resolver(maybePath).resolveOptionally(value)

}
