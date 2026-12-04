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

package v1.createAmendSupplementaryInformation

import api.controllers.{ControllerBaseSpec, ControllerTestRunner}
import api.models.domain.{Nino, TaxYear}
import api.models.errors.{ErrorWrapper, NinoFormatError, RuleOutsideAmendmentWindowError}
import api.models.outcomes.ResponseWrapper
import play.api.Configuration
import play.api.mvc.Result
import play.test.Helpers.PUT
import v1.createAmendSupplementaryInformation.CreateAmendSupplementaryInformationFixtures.*
import v1.createAmendSupplementaryInformation.model.request.CreateAmendSupplementaryInformationRequestData

import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.Future

class CreateAmendSupplementaryInformationControllerSpec
    extends ControllerTestRunner
    with MockCreateAmendSupplementaryInformationService
    with MockCreateAmendSupplementaryInformationValidatorFactory {

  private val taxYear = "2026-27"

  "CreateAmendSupplementaryInformationController" should {
    "return 204 (NO_CONTENT) status" when {
      "the request received is valid" in new Test {
        willUseValidator(returningSuccess(requestData))
        MockCreateAmendSupplementaryInformationService
          .createAmend(requestData)
          .returns(Future.successful(Right(ResponseWrapper(correlationId, ()))))
        runOkTest(expectedStatus = NO_CONTENT)
      }
    }

    "return validation error as per spec" when {
      "the parser validation fails" in new Test {
        willUseValidator(returning(NinoFormatError))
        runErrorTest(NinoFormatError)
      }

      "the service returns an error" in new Test {
        willUseValidator(returningSuccess(requestData))
        MockCreateAmendSupplementaryInformationService
          .createAmend(requestData)
          .returns(Future.successful(Left(ErrorWrapper(correlationId, RuleOutsideAmendmentWindowError))))

        runErrorTest(RuleOutsideAmendmentWindowError)
      }
    }
  }

  private trait Test extends ControllerTest {

    protected val controller: CreateAmendSupplementaryInformationController =
      new CreateAmendSupplementaryInformationController(
        authService = mockEnrolmentsAuthService,
        lookupService = mockMtdIdLookupService,
        service = mockCreateAmendSupplementaryInformationService,
        validatorFactory = mockCreateAmendSupplementaryInformationValidatorFactory,
        cc = cc,
        idGenerator = mockIdGenerator
      )

    MockedAppConfig.featureSwitchConfig.anyNumberOfTimes() returns Configuration(
      "supporting-agents-access-control.enabled" -> false
    )

    MockedAppConfig.endpointAllowsSupportingAgents(controller.endpointName).anyNumberOfTimes() returns false

    protected def callController(): Future[Result] =
      controller.createAmend(validNino, taxYear)(fakeRequest.withBody(mtdRequestBodyJson).withMethod(PUT))

    protected val requestData: CreateAmendSupplementaryInformationRequestData =
      CreateAmendSupplementaryInformationRequestData(Nino(validNino), TaxYear.fromMtd(taxYear), requestBodyModel)

  }

}
