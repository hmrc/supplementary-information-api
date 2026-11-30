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

package internal.upscanCallback.model

import play.api.libs.json.{JsError, Json, OFormat, OWrites, Reads, __}

trait UpscanCallbackRequestBody {
  val reference: String
}

object UpscanCallbackRequestBody {

  implicit val reads: Reads[UpscanCallbackRequestBody] =
    (__ \ "fileStatus").read[String].flatMap {
      case "READY"  => Reads.of[UpscanCallbackSuccessRequestBody].widen
      case "FAILED" => Reads.of[UpscanCallbackFailureRequestBody].widen
      case other    => Reads(_ => JsError(__ \ "fileStatus", s"Unknown fileStatus: $other"))
    }

  implicit val writes: OWrites[UpscanCallbackRequestBody] = {
    case successBody: UpscanCallbackSuccessRequestBody => Json.toJsObject(successBody)
    case failureBody: UpscanCallbackFailureRequestBody => Json.toJsObject(failureBody)
  }

  implicit val format: OFormat[UpscanCallbackRequestBody] = OFormat(reads, writes)
}
