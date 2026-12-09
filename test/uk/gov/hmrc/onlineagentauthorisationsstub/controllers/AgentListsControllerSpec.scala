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

package uk.gov.hmrc.onlineagentauthorisationsstub.controllers

import org.apache.pekko.actor.ActorSystem
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.http.Status
import play.api.libs.json.{JsNull, JsObject, JsValue, Json}
import play.api.mvc.Result
import play.api.test.FakeRequest
import play.api.test.Helpers.*

import scala.concurrent.Future

class AgentListsControllerSpec extends AnyWordSpec with Matchers with GuiceOneAppPerSuite {

  implicit val system: ActorSystem = app.actorSystem

  private lazy val controller: AgentListsController = app.injector.instanceOf[AgentListsController]

  private def countAgentLists(body: JsValue): Future[Result] =
    controller.countAgentLists(
      FakeRequest("POST", "/count-agent-lists")
        .withHeaders("Content-Type" -> "application/json")
        .withBody(body)
    )

  ".countAgentLists" should {

    "return 200 and the agent's counts when there is a file for the agent code" in {
      val result = countAgentLists(Json.obj("agentCode" -> "AGENTCODE1"))

      status(result) shouldBe Status.OK
      contentType(result) shouldBe Some("application/json")
      contentAsJson(result) shouldBe Json.obj("unsubmitted" -> 2, "submitted" -> 3)
    }

    "return 200 and the default counts when there is no file for the agent code" in {
      val result = countAgentLists(Json.obj("agentCode" -> "123456789"))

      status(result) shouldBe Status.OK
      contentAsJson(result) shouldBe Json.obj("unsubmitted" -> 0, "submitted" -> 0)
    }

    "return the default counts, not a file lookup, when the agent code is not alphanumeric" in {
      val result = countAgentLists(Json.obj("agentCode" -> "../AGENTCODE1"))

      status(result) shouldBe Status.OK
      contentAsJson(result) shouldBe Json.obj("unsubmitted" -> 0, "submitted" -> 0)
    }

    "return 500 when the agent code is INTERNALSERVERERROR" in {
      val result = countAgentLists(Json.obj("agentCode" -> AgentListsController.ErrorAgentCode))

      status(result) shouldBe Status.INTERNAL_SERVER_ERROR
      (contentAsJson(result) \ "message").as[String] should include("Stubbed")
    }

    "return 400 when the agent code is missing" in {
      val result = countAgentLists(Json.obj("somethingElse" -> "AGENTCODE1"))

      status(result) shouldBe Status.BAD_REQUEST
      (contentAsJson(result) \ "message").as[String] should include("Invalid payload")
    }

    "return 400 when the payload is not an object" in {
      val result = countAgentLists(Json.toJson(""))

      status(result) shouldBe Status.BAD_REQUEST
      (contentAsJson(result) \ "message").as[String] should include("Invalid payload")
    }
  }

  private def getItems(body: JsValue): Future[Result] =
    controller.getItems(
      FakeRequest("POST", "/get-items")
        .withHeaders("Content-Type" -> "application/json")
        .withBody(body)
    )

  private def itemsRequest(agentId: String): JsValue =
    Json.obj("agentId" -> agentId, "status" -> 1, "startCount" -> 0, "incCount" -> 30)

  ".getItems" should {

    "return 200 and the agent's 2 requests for AGENTCODE1" in {
      val result = getItems(itemsRequest("AGENTCODE1"))

      status(result) shouldBe Status.OK
      contentType(result) shouldBe Some("application/json")
      (contentAsJson(result) \ "totalItems").as[Int] shouldBe 2
      (contentAsJson(result) \ "requests").as[Seq[JsValue]] should have size 2
    }

    Seq("UNDERLIMIT" -> 29, "ATLIMIT" -> 30, "OVERLIMIT" -> 31).foreach { case (agentId, total) =>
      s"return $total requests for $agentId" in {
        val result = getItems(itemsRequest(agentId))

        status(result) shouldBe Status.OK
        (contentAsJson(result) \ "totalItems").as[Int] shouldBe total
        (contentAsJson(result) \ "requests").as[Seq[JsValue]] should have size total
      }
    }

    "return 200 and no requests when there is no file for the agent code" in {
      val result = getItems(itemsRequest("123456789"))

      status(result) shouldBe Status.OK
      contentAsJson(result) shouldBe Json.obj("totalItems" -> 0, "requests" -> Json.arr())
    }

    "return 500 when the agent code is INTERNALSERVERERROR" in {
      val result = getItems(itemsRequest(AgentListsController.ErrorAgentCode))

      status(result) shouldBe Status.INTERNAL_SERVER_ERROR
    }

    "return 400 when a field is missing" in {
      val result = getItems(Json.obj("agentId" -> "AGENTCODE1"))

      status(result) shouldBe Status.BAD_REQUEST
      (contentAsJson(result) \ "message").as[String] should include("Invalid payload")
    }
  }

  private def addItem(body: JsValue): Future[Result] =
    controller.addItem(
      FakeRequest("POST", "/add-item")
        .withHeaders("Content-Type" -> "application/json")
        .withBody(body)
    )

  private def addItemRequest(knownFacts: String): JsObject = Json.obj(
    "irAgentRef"   -> "SA0001",
    "service"      -> "SA",
    "agentOwnRef"  -> "Joe SA",
    "status"       -> 1,
    "gwAgentId"    -> "V3264H",
    "knownFacts"   -> knownFacts,
    "clientName"   -> "",
    "authCode"     -> "",
    "expiryDate"   -> JsNull,
    "tryCount"     -> 0,
    "batchId"      -> JsNull,
    "batchDate"    -> JsNull,
    "emailAddress" -> "test@example.com",
    "channel"      -> JsNull,
    "userId"       -> "cred-123"
  )

  private def knownFactsFor(utr: String): String = s"UTR^$utr|NINO^|POSTCODE^TF3 4ER|ABROADSIGNAL^N|"

  ".addItem" should {

    "return 200 and a new request ID for any other UTR" in {
      val result = addItem(addItemRequest(knownFactsFor("1897676568")))

      status(result) shouldBe Status.OK
      contentType(result) shouldBe Some("application/json")
      contentAsJson(result) shouldBe Json.obj("authReqId" -> 42)
    }

    "return 200 and -1 for the duplicate UTR 1111111111" in {
      val result = addItem(addItemRequest(knownFactsFor(AgentListsController.DuplicateUtr)))

      status(result) shouldBe Status.OK
      contentAsJson(result) shouldBe Json.obj("authReqId" -> -1)
    }

    "return 500 for the error UTR 5000000000" in {
      val result = addItem(addItemRequest(knownFactsFor(AgentListsController.ErrorUtr)))

      status(result) shouldBe Status.INTERNAL_SERVER_ERROR
      (contentAsJson(result) \ "message").as[String] should include("Stubbed")
    }

    "return 200 and a new request ID when the known facts have no UTR" in {
      val result = addItem(addItemRequest("NINO^AB123456C|POSTCODE^TF3 4ER|ABROADSIGNAL^N|"))

      status(result) shouldBe Status.OK
      contentAsJson(result) shouldBe Json.obj("authReqId" -> 42)
    }

    "return 400 when the known facts are missing" in {
      val result = addItem(addItemRequest(knownFactsFor("1897676568")) - "knownFacts")

      status(result) shouldBe Status.BAD_REQUEST
      (contentAsJson(result) \ "message").as[String] should include("Invalid payload")
    }

    "return 400 when the agent code is missing" in {
      val result = addItem(addItemRequest(knownFactsFor("1897676568")) - "gwAgentId")

      status(result) shouldBe Status.BAD_REQUEST
      (contentAsJson(result) \ "message").as[String] should include("Invalid payload")
    }

    "return 400 when the payload is not an object" in {
      val result = addItem(Json.arr())

      status(result) shouldBe Status.BAD_REQUEST
    }
  }
}
