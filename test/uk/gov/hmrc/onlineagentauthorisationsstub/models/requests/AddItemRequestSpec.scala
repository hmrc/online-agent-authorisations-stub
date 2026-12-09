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

package uk.gov.hmrc.onlineagentauthorisationsstub.models.requests

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.libs.json.{JsError, JsNull, Json}

class AddItemRequestSpec extends AnyWordSpec with Matchers {

  private val knownFacts = "UTR^1897676568|NINO^|POSTCODE^TF3 4ER|ABROADSIGNAL^N|"

  "AddItemRequest (JSON)" should {
    "read the agent code and known facts from a full request, ignoring the other fields" in {
      val json = Json.obj(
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

      json.as[AddItemRequest] shouldBe AddItemRequest("V3264H", knownFacts)
    }

    "fail to read when the known facts are missing" in {
      Json.obj("gwAgentId" -> "V3264H").validate[AddItemRequest] shouldBe a[JsError]
    }

    "fail to read when the agent code is missing" in {
      Json.obj("knownFacts" -> knownFacts).validate[AddItemRequest] shouldBe a[JsError]
    }

    "fail to read when every field has the wrong type" in {
      Json.obj("gwAgentId" -> 1, "knownFacts" -> true).validate[AddItemRequest] shouldBe a[JsError]
    }

    "fail to read when the body is not an object" in {
      Json.arr().validate[AddItemRequest] shouldBe a[JsError]
    }
  }

  "AddItemRequest.utr" should {
    "return the value after UTR^ up to the next |" in {
      AddItemRequest("V3264H", knownFacts).utr shouldBe Some("1897676568")
    }

    "return the UTR when it is the last fact, without a trailing |" in {
      AddItemRequest("V3264H", "NINO^|UTR^1111111111").utr shouldBe Some("1111111111")
    }

    "return an empty UTR when the UTR fact is empty" in {
      AddItemRequest("V3264H", "UTR^|NINO^AB123456C|").utr shouldBe Some("")
    }

    "return None when there is no UTR fact" in {
      AddItemRequest("V3264H", "NINO^AB123456C|POSTCODE^TF3 4ER|").utr shouldBe None
    }
  }
}
