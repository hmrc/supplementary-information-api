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

import api.models.errors.RedirectUrlFormatError
import api.utils.UnitSpec
import cats.data.Validated.{Invalid, Valid}

class ResolveRedirectUrlSpec extends UnitSpec {

  private val resolveRedirectUrl = ResolveRedirectUrl(RedirectUrlFormatError)

  "ResolveRedirectUrl" should {
    "return no errors" when {

      "given a valid HTTPS URL" in {
        val result = resolveRedirectUrl("https://example.com")
        result shouldBe Valid("https://example.com")
      }

      "given an uppercase HTTPS scheme" in {
        val result = resolveRedirectUrl("HTTPS://example.com")
        result shouldBe Valid("HTTPS://example.com")
      }

      "given a hostname containing hyphens" in {
        val result = resolveRedirectUrl("https://my-site.com")
        result shouldBe Valid("https://my-site.com")
      }

      "given a localhost URL with a port" in {
        val url    = "https://localhost:8080"
        val result = resolveRedirectUrl(url)
        result shouldBe Valid(url)
      }

      "given a URL containing a path and query parameters" in {
        val url    = "https://example.com/callback?code=123"
        val result = resolveRedirectUrl(url)
        result shouldBe Valid(url)
      }

      "given a valid URL in an Option" in {
        val result = resolveRedirectUrl(Some("https://example.com"))
        result shouldBe Valid(Some("https://example.com"))
      }

      "given an empty Option" in {
        val result = resolveRedirectUrl(None)
        result shouldBe Valid(None)
      }

      "given a valid URL via the companion object apply method" in {
        val result = ResolveRedirectUrl("https://example.com", RedirectUrlFormatError)
        result shouldBe Valid("https://example.com")
      }

      "given a short hostname" in {
        val url    = "https://a.b"
        val result = resolveRedirectUrl(url)
        result shouldBe Valid(url)
      }

      "given a URL containing a port, path, query and fragment" in {
        val url    = "https://example.com:8443/path?key=value#fragment"
        val result = resolveRedirectUrl(url)
        result shouldBe Valid(url)
      }
    }

    "return the expected error" when {

      "given an HTTP URL" in {
        val result = resolveRedirectUrl("http://example.com")
        result shouldBe Invalid(List(RedirectUrlFormatError))
      }

      "given a URL without a scheme" in {
        val result = resolveRedirectUrl("example.com")
        result shouldBe Invalid(List(RedirectUrlFormatError))
      }

      "given a URL without a host" in {
        val result = resolveRedirectUrl("https:///callback")
        result shouldBe Invalid(List(RedirectUrlFormatError))
      }

      "given a URL containing user-info" in {
        val result = resolveRedirectUrl("https://user@example.com")
        result shouldBe Invalid(List(RedirectUrlFormatError))
      }

      "given a URL containing a username and password" in {
        val result = resolveRedirectUrl("https://user:pass@example.com")
        result shouldBe Invalid(List(RedirectUrlFormatError))
      }

      "given a URL containing spaces" in {
        val result = resolveRedirectUrl("https://example.com/invalid path")
        result shouldBe Invalid(List(RedirectUrlFormatError))
      }

      "given an invalid URI escape sequence" in {
        val result = resolveRedirectUrl("https://example.com/%ZZ")
        result shouldBe Invalid(List(RedirectUrlFormatError))
      }

      "given an empty string" in {
        val result = resolveRedirectUrl("")
        result shouldBe Invalid(List(RedirectUrlFormatError))
      }

      "given an invalid URL in an Option" in {
        val result = resolveRedirectUrl(Some("http://example.com"))
        result shouldBe Invalid(List(RedirectUrlFormatError))
      }

      "given an invalid URL via the companion object apply method" in {
        val result = ResolveRedirectUrl("http://example.com", RedirectUrlFormatError)
        result shouldBe Invalid(List(RedirectUrlFormatError))
      }

      "given a whitespace-only URL" in {
        val result = resolveRedirectUrl(" ")
        result shouldBe Invalid(List(RedirectUrlFormatError))
      }

      "given an uppercase HTTP scheme" in {
        val result = resolveRedirectUrl("HTTP://example.com")
        result shouldBe Invalid(List(RedirectUrlFormatError))
      }

      "given a URL without a scheme using www" in {
        val result = resolveRedirectUrl("www.example.com")
        result shouldBe Invalid(List(RedirectUrlFormatError))
      }
    }
  }

}
