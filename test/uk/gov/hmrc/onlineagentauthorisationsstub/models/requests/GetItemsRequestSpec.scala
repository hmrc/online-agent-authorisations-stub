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
import play.api.libs.json.{JsError, Json}

class GetItemsRequestSpec extends AnyWordSpec with Matchers {

  "GetItemsRequest (JSON)" should {
    "read and write the request" in {
      val json = Json.obj("agentId" -> "AGENTCODE1", "status" -> 1, "startCount" -> 0, "incCount" -> 30)

      json.as[GetItemsRequest] shouldBe GetItemsRequest("AGENTCODE1", 1, 0, 30)
      Json.toJson(GetItemsRequest("AGENTCODE1", 1, 0, 30)) shouldBe json
    }

    "fail to read when a field is missing" in {
      Json.obj("agentId" -> "AGENTCODE1").validate[GetItemsRequest] shouldBe a[JsError]
    }

    "fail to read when the agent ID is missing" in {
      Json.obj("status" -> 1, "startCount" -> 0, "incCount" -> 30).validate[GetItemsRequest] shouldBe a[JsError]
    }

    "fail to read when every field has the wrong type" in {
      Json.obj("agentId" -> 1, "status" -> "1", "startCount" -> "0", "incCount" -> "30").validate[GetItemsRequest] shouldBe a[JsError]
    }

    "fail to read when the body is not an object" in {
      Json.arr().validate[GetItemsRequest] shouldBe a[JsError]
    }
  }
}
