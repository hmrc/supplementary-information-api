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

import internal.upscanCallback.model.UpscanCallbackNotification
import org.bson.types.ObjectId
import org.scalamock.handlers.CallHandler
import org.scalamock.scalatest.MockFactory
import org.scalatest.TestSuite
import uk.gov.hmrc.mongo.workitem.{ProcessingStatus, WorkItem}

import java.time.Instant
import scala.concurrent.Future

trait MockUpscanCallbackWorkItemRepository extends TestSuite with MockFactory {

  val mockUpscanCallbackWorkItemRepository: UpscanCallbackWorkItemRepository = mock[UpscanCallbackWorkItemRepository]

  object MockUpscanCallbackWorkItemRepository {

    def save(notification: UpscanCallbackNotification): CallHandler[Future[Unit]] =
      (mockUpscanCallbackWorkItemRepository.save(_: UpscanCallbackNotification)).expects(notification)

    def pullOutstanding(): CallHandler[Future[Option[WorkItem[UpscanCallbackNotification]]]] =
      (mockUpscanCallbackWorkItemRepository.pullOutstanding(_: Instant, _: Instant)).expects(*, *)

    def markAs(id: ObjectId, status: ProcessingStatus): CallHandler[Future[Boolean]] =
      (mockUpscanCallbackWorkItemRepository.markAs(_: ObjectId, _: ProcessingStatus)).expects(id, status)

    def completeAndDelete(id: ObjectId): CallHandler[Future[Boolean]] =
      (mockUpscanCallbackWorkItemRepository.completeAndDelete(_: ObjectId)).expects(id)

  }

  def workItemFor(item: UpscanCallbackNotification, receivedAt: Instant = Instant.now()): WorkItem[UpscanCallbackNotification] =
    WorkItem(
      id = new ObjectId(),
      receivedAt = receivedAt,
      updatedAt = receivedAt,
      availableAt = receivedAt,
      status = ProcessingStatus.ToDo,
      failureCount = 0,
      item = item
    )

}
