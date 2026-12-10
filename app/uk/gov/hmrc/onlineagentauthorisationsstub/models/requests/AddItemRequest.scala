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

import play.api.libs.json.{Json, Reads}

/**
 * A new authorisation request. oaa-exb's body has more fields, but the stub only needs these, so others are ignored.
 *
 * @param gwAgentId  the agent code
 * @param knownFacts the client's known facts, e.g. `UTR^1897676568|NINO^|POSTCODE^TF3 4ER|ABROADSIGNAL^N|`
 */
case class AddItemRequest(gwAgentId: String, knownFacts: String) {

  /** The client's UTR: the value after `UTR^`, up to the next `|`. */
  def utr: Option[String] = AddItemRequest.UtrPattern.findFirstMatchIn(knownFacts).map(_.group(1))
}

object AddItemRequest {
  private val UtrPattern = """UTR\^([^|]*)""".r

  implicit val reads: Reads[AddItemRequest] = Json.reads[AddItemRequest]
}
