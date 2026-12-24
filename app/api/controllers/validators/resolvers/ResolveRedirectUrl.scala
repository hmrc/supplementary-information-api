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

import api.models.errors.MtdError
import cats.data.Validated
import cats.data.Validated.{Invalid, Valid}

import java.net.{URI, URISyntaxException}

case class ResolveRedirectUrl(error: MtdError) extends ResolverSupport {

  private def isValidRedirectUrl(uri: URI): Boolean =
    Option(uri.getScheme).exists(_.equalsIgnoreCase("https")) && uri.getHost != null && uri.getRawUserInfo == null

  val resolver: Resolver[String, String] = value =>
    try {
      val uri = new URI(value)
      if (isValidRedirectUrl(uri)) Valid(value) else Invalid(List(error))
    } catch {
      case _: URISyntaxException => Invalid(List(error))
    }

  def apply(value: String): Validated[Seq[MtdError], String] = resolver(value)

  def apply(value: Option[String]): Validated[Seq[MtdError], Option[String]] = resolver.resolveOptionally(value)
}

object ResolveRedirectUrl {

  def apply(value: String, error: MtdError): Validated[Seq[MtdError], String] = {
    val resolver = ResolveRedirectUrl(error)
    resolver(value)
  }

  def apply(value: Option[String], error: MtdError): Validated[Seq[MtdError], Option[String]] = {
    val resolver = ResolveRedirectUrl(error)
    resolver(value)
  }

}
