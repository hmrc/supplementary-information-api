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

package internal.upscanCallback

import api.config.AppConfig
import internal.upscanCallback.model.UpscanCallbackRequestBody
import uk.gov.hmrc.mongo.MongoComponent
import uk.gov.hmrc.mongo.workitem.{WorkItemFields, WorkItemRepository}

import java.time.{Duration, Instant}
import javax.inject.{Inject, Singleton}
import scala.concurrent.ExecutionContext

@Singleton
class UpscanCallbackWorkItemRepository @Inject() (appConfig: AppConfig, mongoComponent: MongoComponent)(implicit ec: ExecutionContext)
    extends WorkItemRepository[UpscanCallbackRequestBody](
      collectionName = "upscanCallbackNotifications",
      mongoComponent = mongoComponent,
      itemFormat = UpscanCallbackRequestBody.format,
      workItemFields = WorkItemFields.default
    ) {
  override def now(): Instant = Instant.now()

  override val inProgressRetryAfter: Duration = appConfig.workItemInProgressRetryAfter
}
