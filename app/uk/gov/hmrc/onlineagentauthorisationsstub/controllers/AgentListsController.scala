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

import play.api.libs.json.{JsPath, JsValue, Json, JsonValidationError, Reads}
import play.api.mvc.{Action, ControllerComponents, Request, Result}
import uk.gov.hmrc.onlineagentauthorisationsstub.models.requests.{AddItemRequest, CountAgentListsRequest, GetItemsRequest}
import uk.gov.hmrc.onlineagentauthorisationsstub.util.StubResource
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController

import javax.inject.{Inject, Singleton}
import scala.concurrent.Future

@Singleton()
class AgentListsController @Inject()(cc: ControllerComponents)
  extends BackendController(cc) with StubResource {

  import AgentListsController.*

  def countAgentLists: Action[JsValue] = Action.async(parse.json) { implicit request =>
    stubbed[CountAgentListsRequest]("countAgentLists", CountAgentListsFile)(_.agentCode)
  }

  def getItems: Action[JsValue] = Action.async(parse.json) { implicit request =>
    stubbed[GetItemsRequest]("getItems", GetItemsFile)(_.agentId)
  }

  /** Validates the body, then returns a duplicate (-1), a 500 or a new request ID, depending on the client's UTR. */
  def addItem: Action[JsValue] = Action.async(parse.json) { implicit request =>
    request.body.validate[AddItemRequest].fold(
      invalidPayload("addItem"),
      payload =>
        Future.successful(payload.utr match {
          case Some(DuplicateUtr) =>
            logger.info(s"[AgentListsController][addItem]: Returning a stubbed duplicate")
            Ok(Json.obj("authReqId" -> DuplicateAuthReqId))
          case Some(ErrorUtr) =>
            logger.info(s"[AgentListsController][addItem]: Returning a stubbed 500")
            InternalServerError(Json.obj("message" -> "Stubbed internal server error"))
          case _ =>
            Ok(Json.obj("authReqId" -> NewAuthReqId))
        })
    )
  }

  /** Validates the body, then returns the agent code's file, the default file, or a 500 for the error agent code. */
  private def stubbed[A: Reads](method: String, fileName: String)(agentCode: A => String)
                               (implicit request: Request[JsValue]): Future[Result] =
    request.body.validate[A].fold(
      invalidPayload(method),
      payload =>
        agentCode(payload) match {
          case ErrorAgentCode =>
            logger.info(s"[AgentListsController][$method]: Returning a stubbed 500")
            Future.successful(InternalServerError(Json.obj("message" -> "Stubbed internal server error")))
          case code =>
            val agentPath = s"$basePath/$code/$fileName"
            val path      = if (code.matches(SafeAgentCode) && resourceExists(agentPath)) agentPath else defaultPath(fileName)
            logger.info(s"[AgentListsController][$method]: Returning $path")
            Future.successful(jsonResourceAsResponse(path))
        }
    )

  private def invalidPayload(method: String)(invalid: scala.collection.Seq[(JsPath, scala.collection.Seq[JsonValidationError])]): Future[Result] = {
    logger.error(s"[AgentListsController][$method]: Failed to validate payload, errors: $invalid")
    Future.successful(BadRequest(Json.obj("message" -> s"Invalid payload: $invalid")))
  }
}

object AgentListsController {
  val ErrorAgentCode: String        = "INTERNALSERVERERROR"
  private val SafeAgentCode: String = "[A-Za-z0-9]+"
  private val basePath: String      = "/resources.agentLists"
  val CountAgentListsFile: String   = "countAgentLists.json"
  val GetItemsFile: String          = "getItems.json"

  /** add-item scenarios, keyed on the client's UTR in knownFacts. */
  val DuplicateUtr: String       = "1111111111"
  val ErrorUtr: String           = "5000000000"
  val DuplicateAuthReqId: Long   = -1L
  val NewAuthReqId: Long         = 42L

  def defaultPath(fileName: String): String = s"$basePath/default/$fileName"
}
