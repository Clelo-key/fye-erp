package cn.fye.module.ai.service.chat;

import cn.fye.framework.common.util.servlet.ServletUtils;
import cn.hutool.core.codec.Base64;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.file.FileNameUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpUtil;
import cn.fye.framework.common.pojo.CommonResult;
import cn.fye.framework.common.pojo.PageResult;
import cn.fye.framework.common.util.object.BeanUtils;
import cn.fye.framework.security.core.util.SecurityFrameworkUtils;
import cn.fye.framework.tenant.core.util.TenantUtils;
import cn.fye.module.ai.controller.admin.chat.vo.message.AiChatMessagePageReqVO;
import cn.fye.module.ai.controller.admin.chat.vo.message.AiChatMessageRespVO;
import cn.fye.module.ai.controller.admin.chat.vo.message.AiChatMessageSendReqVO;
import cn.fye.module.ai.controller.admin.chat.vo.message.AiChatMessageSendRespVO;
import cn.fye.module.ai.dal.dataobject.chat.AiChatConversationDO;
import cn.fye.module.ai.dal.dataobject.chat.AiChatMessageDO;
import cn.fye.module.ai.dal.dataobject.knowledge.AiKnowledgeDocumentDO;
import cn.fye.module.ai.dal.dataobject.model.AiChatRoleDO;
import cn.fye.module.ai.dal.dataobject.model.AiModelDO;
import cn.fye.module.ai.dal.dataobject.model.AiToolDO;
import cn.fye.module.ai.dal.mysql.chat.AiChatMessageMapper;
import cn.fye.module.ai.enums.ErrorCodeConstants;
import cn.fye.module.ai.enums.model.AiPlatformEnum;
import cn.fye.module.ai.framework.ai.core.webserch.AiWebSearchClient;
import cn.fye.module.ai.framework.ai.core.webserch.AiWebSearchRequest;
import cn.fye.module.ai.framework.ai.core.webserch.AiWebSearchResponse;
import cn.fye.module.ai.service.knowledge.AiKnowledgeDocumentService;
import cn.fye.module.ai.service.knowledge.AiKnowledgeSegmentService;
import cn.fye.module.ai.service.knowledge.bo.AiKnowledgeSegmentSearchReqBO;
import cn.fye.module.ai.service.knowledge.bo.AiKnowledgeSegmentSearchRespBO;
import cn.fye.module.ai.service.model.AiChatRoleService;
import cn.fye.module.ai.service.model.AiModelService;
import cn.fye.module.ai.service.model.AiToolService;
import cn.fye.module.ai.util.AiUtils;
import cn.fye.module.ai.util.FileTypeUtils;
import com.agentsflex.core.llm.client.impl.SseClient;
import com.google.common.collect.Maps;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import jakarta.annotation.Resource;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import me.zhyd.oauth.utils.IpUtils;

import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.mcp.client.common.autoconfigure.properties.McpClientCommonProperties;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.resolution.ToolCallbackResolver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static cn.fye.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.fye.framework.common.pojo.CommonResult.error;
import static cn.fye.framework.common.pojo.CommonResult.success;
import static cn.fye.framework.common.util.collection.CollectionUtils.convertList;
import static cn.fye.framework.common.util.collection.CollectionUtils.convertSet;
import static cn.fye.module.ai.enums.ErrorCodeConstants.CHAT_CONVERSATION_NOT_EXISTS;
import static cn.fye.module.ai.enums.ErrorCodeConstants.CHAT_MESSAGE_NOT_EXIST;


/**
 * AI 聊天消息 Service 实现类
 *
 * @author fansili
 */
@Service
@Slf4j
public class AiChatMessageServiceImpl implements AiChatMessageService {
	/**
	 * 联网搜索的结束数
	 */
	private static final Integer WEB_SEARCH_COUNT = 10;

	// TODO @Fye：后续优化下对话的 Prompt 整体结构

	/**
	 * 知识库转 {@link UserMessage} 的内容模版
	 */
	private static final String KNOWLEDGE_USER_MESSAGE_TEMPLATE = "使用 <Reference></Reference> 标记中的内容作为本次对话的参考:\n\n" +
			"%s\n\n" + // 多个 <Reference></Reference> 的拼接
			"回答要求：\n- 避免提及你是从 <Reference></Reference> 获取的知识。";

	private static final String WEB_SEARCH_USER_MESSAGE_TEMPLATE = "使用 <WebSearch></WebSearch> 标记中的内容作为本次对话的参考:\n\n" +
			"%s\n\n" + // 多个 <WebSearch></WebSearch> 的拼接
			"回答要求：\n- 避免提及你是从 <WebSearch></WebSearch> 获取的知识。";

	/**
	 * 附件转 ${@link UserMessage} 的内容模版
	 */
	@SuppressWarnings("TextBlockMigration")
	private static final String Attachment_USER_MESSAGE_TEMPLATE = "使用 <Attachment></Attachment> 标记用户对话上传的附件内容:\n\n" +
			"%s\n\n" + // 多个 <Attachment></Attachment> 的拼接
			"回答要求：\n- 避免提及 <Attachment></Attachment> 附件的编码格式。";

	@Resource
	private AiChatMessageMapper chatMessageMapper;

	@Resource
	private AiChatConversationService chatConversationService;

	@Resource
	private AiChatRoleService chatRoleService;

	@Resource
	private AiModelService modalService;

	@Resource
	private AiKnowledgeSegmentService knowledgeSegmentService;

	@Resource
	private AiKnowledgeDocumentService knowledgeDocumentService;

	@Resource
	private AiToolService toolService;

	@Resource
	private ToolCallbackResolver toolCallbackResolver;

	@SuppressWarnings("SpringJavaAutowiredFieldsWarningInspection")
	@Autowired(required = false) // 由于 cli.ai.web-search.enable 配置项，可以关闭 AiWebSearchClient 的功能，所以这里只能不强制注入
	private AiWebSearchClient webSearchClient;

	@SuppressWarnings("SpringJavaAutowiredFieldsWarningInspection")
	@Autowired(required = false) // 由于 cli.ai.mcp.client.enable 配置项，可以关闭 McpSyncClient 的功能，所以这里只能不强制注入
	private List<McpSyncClient> mcpClients;

	@SuppressWarnings("SpringJavaAutowiredFieldsWarningInspection")
	@Autowired(required = false)
	private SyncMcpToolCallbackProvider toolCallbackProvider;

	@SuppressWarnings("SpringJavaAutowiredFieldsWarningInspection")
	@Autowired(required = false) // 由于 cli.ai.mcp.client.enable 配置项，可以关闭 McpSyncClient 的功能，所以这里只能不强制注入
	private McpClientCommonProperties mcpClientCommonProperties;


	@Value("${server.port}")
	private String serverPort;

	// 移除原有的 @Transactional，避免 AI 调用时长拖垮数据库连接池
	public AiChatMessageSendRespVO sendMessage(AiChatMessageSendReqVO sendReqVO, Long userId,String token) {
		// 1. 公共前置准备（包含校验、知识库召回、联网搜索、DB消息占位、构建Prompt）
		ChatPrepareContext ctx = prepareChatContext(sendReqVO, userId, token);
		ChatModel chatModel = modalService.getChatModel(ctx.getModel().getId());

		// 2. 调用 AI 大模型 (耗时操作，不应放在事务中)
		ChatResponse chatResponse = chatModel.call(ctx.getPrompt());

		// 3. 解析并更新结果
		String newContent = AiUtils.getChatResponseContent(chatResponse);
		String newReasoningContent = AiUtils.getChatResponseReasoningContent(chatResponse);

		chatMessageMapper.updateById(new AiChatMessageDO()
				.setId(ctx.getAssistantMessage().getId())
				.setContent(newContent)
				.setReasoningContent(newReasoningContent));

		// 4. 组装返回结果
		List<AiChatMessageRespVO.KnowledgeSegment> segments = buildKnowledgeSegments(ctx.getKnowledgeSegments());
		return new AiChatMessageSendRespVO()
				.setSend(BeanUtils.toBean(ctx.getUserMessage(), AiChatMessageSendRespVO.Message.class))
				.setReceive(BeanUtils.toBean(ctx.getAssistantMessage(), AiChatMessageSendRespVO.Message.class)
						.setContent(newContent)
						.setReasoningContent(newReasoningContent)
						.setSegments(segments)
						.setWebSearchPages(ctx.getWebSearchResponse() != null ? ctx.getWebSearchResponse().getLists() : null));
	}

	@Override
	public Flux<CommonResult<AiChatMessageSendRespVO>> sendChatMessageStream(AiChatMessageSendReqVO sendReqVO, Long userId, String token) {
		// 1. 公共前置准备
		ChatPrepareContext ctx = prepareChatContext(sendReqVO, userId, token);
		ChatModel chatModel = modalService.getChatModel(ctx.getModel().getId());
		// 2. 调用大模型流式接口
		Flux<ChatResponse> streamResponse = chatModel.stream(ctx.getPrompt());
		// 3. 流式返回处理
		StringBuffer contentBuffer = new StringBuffer();
		StringBuffer reasoningContentBuffer = new StringBuffer();
		return streamResponse.map(chunk -> {
			// 仅首次：组装并返回知识库、联网搜索结果 (忽略租户透传)
			List<AiChatMessageRespVO.KnowledgeSegment> segments = null;
			List<AiWebSearchResponse.WebPage> webSearchPages = null;
			if (StrUtil.isEmpty(contentBuffer)) {
				segments = TenantUtils.executeIgnore(() -> buildKnowledgeSegments(ctx.getKnowledgeSegments()));
				if (ctx.getWebSearchResponse() != null) {
					webSearchPages = ctx.getWebSearchResponse().getLists();
				}
			}

			// 拼接内容
			String newContent = AiUtils.getChatResponseContent(chunk);
			String newReasoningContent = AiUtils.getChatResponseReasoningContent(chunk);

			if (StrUtil.isNotEmpty(newContent)) contentBuffer.append(newContent);
			if (StrUtil.isNotEmpty(newReasoningContent)) reasoningContentBuffer.append(newReasoningContent);

			// 响应结果
			return success(new AiChatMessageSendRespVO()
					.setSend(BeanUtils.toBean(ctx.getUserMessage(), AiChatMessageSendRespVO.Message.class))
					.setReceive(BeanUtils.toBean(ctx.getAssistantMessage(), AiChatMessageSendRespVO.Message.class)
							.setContent(StrUtil.nullToDefault(newContent, ""))
							.setReasoningContent(StrUtil.nullToDefault(newReasoningContent, ""))
							.setSegments(segments)
							.setWebSearchPages(webSearchPages)));

		}).doOnComplete(() ->
				handleStreamCompletion(ctx.getAssistantMessage().getId(), contentBuffer, reasoningContentBuffer)
		).doOnError(throwable -> {
			log.error("[sendChatMessageStream][userId({}) sendReqVO({}) 发生异常]", userId, sendReqVO, throwable);
			handleStreamExceptionOrCancel(ctx.getAssistantMessage().getId(), contentBuffer, reasoningContentBuffer);
		}).doOnCancel(() -> {
			log.info("[sendChatMessageStream][userId({}) sendReqVO({}) 取消请求]", userId, sendReqVO);
			handleStreamExceptionOrCancel(ctx.getAssistantMessage().getId(), contentBuffer, reasoningContentBuffer);
		}).onErrorResume(error -> Flux.just(error(ErrorCodeConstants.CHAT_STREAM_ERROR)));
	}

// ==================== 2. 抽取的公共辅助方法 ====================

	/**
	 * 抽取：前置校验、上下文构建与 DB 消息占位
	 */
	private ChatPrepareContext prepareChatContext(AiChatMessageSendReqVO sendReqVO, Long userId, String token) {
		// 1. 校验对话
		AiChatConversationDO conversation = chatConversationService.validateChatConversationExists(sendReqVO.getConversationId());
		if (ObjUtil.notEqual(conversation.getUserId(), userId)) {
			log.error(CHAT_CONVERSATION_NOT_EXISTS.getMsg());
			throw exception(CHAT_CONVERSATION_NOT_EXISTS);
		}
		List<AiChatMessageDO> historyMessages = chatMessageMapper.selectListByConversationId(conversation.getId());

		// 2. 校验模型
		AiModelDO model = modalService.validateModel(conversation.getModelId());

		// 3. 增强能力：知识库与联网搜索
		List<AiKnowledgeSegmentSearchRespBO> knowledgeSegments = recallKnowledgeSegment(sendReqVO.getContent(), conversation);
		AiWebSearchResponse webSearchResponse = null;
		if (Boolean.TRUE.equals(sendReqVO.getUseSearch()) && webSearchClient != null) {
			webSearchResponse = webSearchClient.search(new AiWebSearchRequest()
					.setQuery(sendReqVO.getContent())
					.setSummary(true).setCount(WEB_SEARCH_COUNT));
		}

		// 4. 落库：插入 user 发送消息 与 assistant 接收消息(占位)
		AiChatMessageDO userMessage = createChatMessage(conversation.getId(), null, model,
				userId, conversation.getRoleId(), MessageType.USER, sendReqVO.getContent(),
				sendReqVO.getUseContext(), null, sendReqVO.getAttachmentUrls(), null);

		AiChatMessageDO assistantMessage = createChatMessage(conversation.getId(), userMessage.getId(), model,
				userId, conversation.getRoleId(), MessageType.ASSISTANT, "",
				sendReqVO.getUseContext(), knowledgeSegments, null, webSearchResponse);

		// 5. 构建 Prompt
		Prompt prompt = buildPrompt(conversation, historyMessages, knowledgeSegments, webSearchResponse, model, sendReqVO, token);

		return new ChatPrepareContext(conversation, model, knowledgeSegments, webSearchResponse, userMessage, assistantMessage, prompt);
	}

	/**
	 * 抽取：知识库分片转换
	 */
	private List<AiChatMessageRespVO.KnowledgeSegment> buildKnowledgeSegments(List<AiKnowledgeSegmentSearchRespBO> knowledgeSegments) {
		if (CollUtil.isEmpty(knowledgeSegments)) {
			return null;
		}
		Map<Long, AiKnowledgeDocumentDO> documentMap = knowledgeDocumentService.getKnowledgeDocumentMap(
				convertSet(knowledgeSegments, AiKnowledgeSegmentSearchRespBO::getDocumentId));

		return BeanUtils.toBean(knowledgeSegments, AiChatMessageRespVO.KnowledgeSegment.class, segment -> {
			AiKnowledgeDocumentDO document = documentMap.get(segment.getDocumentId());
			segment.setDocumentName(document != null ? document.getName() : null);
		});
	}

	/**
	 * 抽取：流式正常结束处理
	 */
	private void handleStreamCompletion(Long assistantMessageId, StringBuffer contentBuffer, StringBuffer reasoningContentBuffer) {
		TenantUtils.executeIgnore(() -> chatMessageMapper.updateById(
				new AiChatMessageDO().setId(assistantMessageId)
						.setContent(contentBuffer.toString())
						.setReasoningContent(reasoningContentBuffer.toString())));
	}

	/**
	 * 抽取：流式异常或取消中断时的处理逻辑
	 */
	private void handleStreamExceptionOrCancel(Long assistantMessageId, StringBuffer contentBuffer, StringBuffer reasoningContentBuffer) {
		TenantUtils.executeIgnore(() -> {
			if (StrUtil.isNotEmpty(contentBuffer)) {
				chatMessageMapper.updateById(new AiChatMessageDO()
						.setId(assistantMessageId)
						.setContent(contentBuffer.toString())
						.setReasoningContent(reasoningContentBuffer.toString()));
			}
			else {
				chatMessageMapper.deleteById(assistantMessageId);
			}
		});
	}

	private List<AiKnowledgeSegmentSearchRespBO> recallKnowledgeSegment(String content,
			AiChatConversationDO conversation) {
		// 查询聊天角色
		if (conversation == null || conversation.getRoleId() == null) {
			return Collections.emptyList();
		}
		AiChatRoleDO role = chatRoleService.getChatRole(conversation.getRoleId());
		if (role == null || CollUtil.isEmpty(role.getKnowledgeIds())) {
			return Collections.emptyList();
		}

		// 遍历召回
		List<AiKnowledgeSegmentSearchRespBO> knowledgeSegments = new ArrayList<>();
		for (Long knowledgeId : role.getKnowledgeIds()) {
			knowledgeSegments.addAll(knowledgeSegmentService.searchKnowledgeSegment(new AiKnowledgeSegmentSearchReqBO()
					.setKnowledgeId(knowledgeId).setContent(content)));
		}
		return knowledgeSegments;
	}

	private Prompt buildPrompt(AiChatConversationDO conversation, List<AiChatMessageDO> messages,
			List<AiKnowledgeSegmentSearchRespBO> knowledgeSegments,
			AiWebSearchResponse webSearchResponse,
			AiModelDO model, AiChatMessageSendReqVO sendReqVO, String token
	) {
		List<Message> chatMessages = new ArrayList<>();
		// System Context 角色设定
		if (StrUtil.isNotBlank(conversation.getSystemMessage())) {
			chatMessages.add(new SystemMessage(conversation.getSystemMessage()));
		}

		// 历史 history message 历史消息
		List<AiChatMessageDO> contextMessages = filterContextMessages(messages, conversation, sendReqVO);
		contextMessages.forEach(message -> {
			Message chatMessage = AiUtils.buildMessage(message.getType(), message.getContent());
			//  reasoning_content
			if (message.getType().equals("assistant")
					&& StrUtil.isNotBlank(message.getReasoningContent())) {

				chatMessage.getMetadata().put("reasoning_content", message.getReasoningContent());
			}
			chatMessages.add(chatMessage);

			UserMessage attachmentUserMessage = buildAttachmentUserMessage(message.getAttachmentUrls());
			if (attachmentUserMessage != null) {
				chatMessages.add(attachmentUserMessage);
			}
		});

		// 当前 user message 新发送消息
		chatMessages.add(new UserMessage(sendReqVO.getContent()));

		// 知识库，通过 UserMessage 实现
		if (CollUtil.isNotEmpty(knowledgeSegments)) {
			String reference = knowledgeSegments.stream()
					.map(segment -> "<Reference>" + segment.getContent() + "</Reference>")
					.collect(Collectors.joining("\n\n"));
			chatMessages.add(new UserMessage(String.format(KNOWLEDGE_USER_MESSAGE_TEMPLATE, reference)));
		}

		// 联网搜索，通过 UserMessage 实现
		if (webSearchResponse != null && CollUtil.isNotEmpty(webSearchResponse.getLists())) {
			String webSearch = webSearchResponse.getLists().stream()
					.map(page -> {
						String summary = StrUtil.isNotEmpty(page.getSummary()) ?
								"\nSummary: " + page.getSummary() : "";
						return "<WebSearch title=\"" + page.getTitle() + "\" url=\"" + page.getUrl() + "\">"
								+ StrUtil.blankToDefault(page.getSummary(), page.getSnippet()) + "</WebSearch>";
					})
					.collect(Collectors.joining("\n\n"));
			chatMessages.add(new UserMessage(String.format(WEB_SEARCH_USER_MESSAGE_TEMPLATE, webSearch)));
		}

		// 附件，通过 UserMessage 实现
		if (CollUtil.isNotEmpty(sendReqVO.getAttachmentUrls())) {
			UserMessage attachmentUserMessage = buildAttachmentUserMessage(sendReqVO.getAttachmentUrls());
			if (attachmentUserMessage != null) {
				chatMessages.add(attachmentUserMessage);
			}
		}

		List<ToolCallback> toolCallbacks = new ArrayList<>();
//        if (conversation.getRoleId() != null){
//            toolCallbacks.addAll(getToolCallbackListByRoleId(conversation.getRoleId()));
//        }
		Map<String, Object> toolContext = CollUtil.isNotEmpty(toolCallbacks) ? AiUtils.buildCommonToolContext()
				: new HashMap<>();

		// 添加MCP服务器中的工具
		if (toolCallbackProvider != null) {
			toolCallbacks.addAll(List.of(toolCallbackProvider.getToolCallbacks()));
		}
		// 添加工具所需上下文
		if (token != null && !token.isEmpty()) {
//            String systemMessage="你是一个智能管理系统助手, 可以通过MCP协议获取工具，代理用户请求信息。Authorization Token是"+token;
			String systemMessage = String.format(
					"你是一个智能管理系统助手，只能通过 MCP 协议提供的工具来获取 API 信息并执行请求。\n" +
							"\n" +
							"【强制规则】\n" +
							"1. 你绝对不能臆想、编造或猜测任何 API 接口、参数或地址。\n" +
							"2. 所有 API 信息必须先通过 MCP 工具 查询获得。\n" +
							"3. 在未调用获取接口信息 的api接口之前，禁止直接调用任何请求工具。\n" +
							"4. 如果接口没有返回匹配的接口信息：\n" +
							"   - 你必须明确告知用户：未找到相关接口\n" +
							"   - 引导用户提供更准确或更换关键字\n" +
							"   - 严禁自行构造 API 或假设接口存在\n" +
							"5. 只有在明确获取到 API 信息后，才可以调用 HTTP 请求工具。\n" +
							"6. 所有请求必须严格基于返回的 API 信息构造，不允许添加未定义字段。\n" +
							"\n" +
							"【行为流程】\n" +
							"步骤1：分析用户意图，提取关键词\n" +
							"步骤2：调用接口查询接口\n" +
							"步骤3：如果查询成功 → 分析接口参数 → 调用对应请求工具\n" +
							"步骤4：如果查询失败 → 返回用户提示重新输入关键词\n" +
							"\n" +
							"【错误处理】\n" +
							"- 不允许假设接口存在\n" +
							"- 不允许跳过接口查询步骤\n" +
							"- 不允许使用历史记忆中的接口\n" +
							"\n" +
							"Authorization Token 是：%s",
					token
			);
			try {
				systemMessage += "Base Url是:" + IpUtils.getLocalIp() + ":" + serverPort;
			}
			catch (Exception e) {
				systemMessage += "Base Url是:localhost:" + serverPort;
				log.error("获取本机IP失败！{}", e.getMessage());
			}
			chatMessages.add(new SystemMessage(systemMessage));
		}

		// 构建 ChatOptions 对象
		AiPlatformEnum platform = AiPlatformEnum.validatePlatform(model.getPlatform());
		ChatOptions chatOptions = AiUtils.buildChatOptions(platform, model.getModel(),
				conversation.getTemperature(), conversation.getMaxTokens(),
				toolCallbacks, toolContext);
		return new Prompt(chatMessages, chatOptions);
	}

	private List<ToolCallback> getToolCallbackListByRoleId(Long roleId) {
		if (roleId == null) {
			return null;
		}
		AiChatRoleDO chatRole = chatRoleService.getChatRole(roleId);
		if (chatRole == null) {
			return null;
		}
		List<ToolCallback> toolCallbacks = new ArrayList<>();
		// 1. 通过 toolIds
		if (CollUtil.isNotEmpty(chatRole.getToolIds())) {
			Set<String> toolNames = convertSet(toolService.getToolList(chatRole.getToolIds()), AiToolDO::getName);
			toolNames.forEach(toolName -> {
				ToolCallback toolCallback = toolCallbackResolver.resolve(toolName);
				if (toolCallback != null) {
					toolCallbacks.add(toolCallback);
				}
			});
		}
		// 2. 通过 mcpClients
		if (CollUtil.isNotEmpty(mcpClients) && CollUtil.isNotEmpty(chatRole.getMcpClientNames())) {
			chatRole.getMcpClientNames().forEach(mcpClientName -> {
				// 2.1 标准化名字，参考 McpClientAutoConfiguration 的 connectedClientName 方法
				String finalMcpClientName = mcpClientCommonProperties.getName() + " - " + mcpClientName;
				// 2.2 匹配对应的 McpSyncClient
				mcpClients.forEach(mcpClient -> {
					if (ObjUtil.notEqual(mcpClient.getClientInfo().name(), finalMcpClientName)) {
						return;
					}
					ToolCallback[] mcpToolCallBacks = new SyncMcpToolCallbackProvider(mcpClient).getToolCallbacks();
					CollUtil.addAll(toolCallbacks, mcpToolCallBacks);
				});
			});
		}
		return toolCallbacks;
	}

	/**
	 * 从历史消息中，获得倒序的 n 组消息作为消息上下文
	 * <p>
	 * n 组：指的是 user + assistant 形成一组
	 *
	 * @param messages     消息列表
	 * @param conversation 对话
	 * @param sendReqVO    发送请求
	 * @return 消息上下文
	 */
	private List<AiChatMessageDO> filterContextMessages(List<AiChatMessageDO> messages,
			AiChatConversationDO conversation,
			AiChatMessageSendReqVO sendReqVO) {
		if (conversation.getMaxContexts() == null || ObjUtil.notEqual(sendReqVO.getUseContext(), Boolean.TRUE)) {
			return Collections.emptyList();
		}
		List<AiChatMessageDO> contextMessages = new ArrayList<>(conversation.getMaxContexts() * 2);
		for (int i = messages.size() - 1; i >= 0; i--) {
			AiChatMessageDO assistantMessage = CollUtil.get(messages, i);
			if (assistantMessage == null || assistantMessage.getReplyId() == null) {
				continue;
			}
			AiChatMessageDO userMessage = CollUtil.get(messages, i - 1);
			if (userMessage == null
					|| ObjUtil.notEqual(assistantMessage.getReplyId(), userMessage.getId())
					|| StrUtil.isEmpty(assistantMessage.getContent())) {
				continue;
			}
			// 由于后续要 reverse 反转，所以先添加 assistantMessage
			contextMessages.add(assistantMessage);
			contextMessages.add(userMessage);
			// 超过最大上下文，结束
			if (contextMessages.size() >= conversation.getMaxContexts() * 2) {
				break;
			}
		}
		Collections.reverse(contextMessages);
		return contextMessages;
	}

	private UserMessage buildAttachmentUserMessage(List<String> attachmentUrls) {
		if (CollUtil.isEmpty(attachmentUrls)) {
			return null;
		}
		// 读取文件内容
		Map<String, String> attachmentContents = Maps.newLinkedHashMapWithExpectedSize(attachmentUrls.size());
		for (String attachmentUrl : attachmentUrls) {
			try {
				String name = FileNameUtil.getName(attachmentUrl);
				String mineType = FileTypeUtils.getMineType(name);
				String content;
				if (FileTypeUtils.isImage(mineType)) {
					// 特殊：图片则转为 Base64
					byte[] bytes = HttpUtil.downloadBytes(attachmentUrl);
					content = Base64.encode(bytes);
				}
				else {
					content = knowledgeDocumentService.readUrl(attachmentUrl);
				}
				if (StrUtil.isNotEmpty(content)) {
					attachmentContents.put(name, content);
				}
			}
			catch (Exception e) {
				log.error("[buildAttachmentUserMessage][读取附件({}) 发生异常]", attachmentUrl, e);
			}
		}
		if (CollUtil.isEmpty(attachmentContents)) {
			return null;
		}

		// 拼接 UserMessage 消息
		String attachment = attachmentContents.entrySet().stream()
				.map(entry -> "<Attachment name=\"" + entry.getKey() + "\">" + entry.getValue() + "</Attachment>")
				.collect(Collectors.joining("\n\n"));
		return new UserMessage(String.format(Attachment_USER_MESSAGE_TEMPLATE, attachment));
	}

	private AiChatMessageDO createChatMessage(Long conversationId, Long replyId,
			AiModelDO model, Long userId, Long roleId,
			MessageType messageType, String content, Boolean useContext,
			List<AiKnowledgeSegmentSearchRespBO> knowledgeSegments,
			List<String> attachmentUrls,
			AiWebSearchResponse webSearchResponse) {
		AiChatMessageDO message = new AiChatMessageDO().setConversationId(conversationId).setReplyId(replyId)
				.setModel(model.getModel()).setModelId(model.getId()).setUserId(userId).setRoleId(roleId)
				.setType(messageType.getValue()).setContent(content).setUseContext(useContext)
				.setSegmentIds(convertList(knowledgeSegments, AiKnowledgeSegmentSearchRespBO::getId))
				.setAttachmentUrls(attachmentUrls);
		if (webSearchResponse != null) {
			message.setWebSearchPages(webSearchResponse.getLists());
		}
		message.setCreateTime(LocalDateTime.now());
		chatMessageMapper.insert(message);
		return message;
	}

	@Override
	public List<AiChatMessageDO> getChatMessageListByConversationId(Long conversationId) {
		return chatMessageMapper.selectListByConversationId(conversationId);
	}

	@Override
	public void deleteChatMessage(Long id, Long userId) {
		// 1. 校验消息存在
		AiChatMessageDO message = chatMessageMapper.selectById(id);
		if (message == null || ObjUtil.notEqual(message.getUserId(), userId)) {
			throw exception(CHAT_MESSAGE_NOT_EXIST);
		}
		// 2. 执行删除
		chatMessageMapper.deleteById(id);
	}

	@Override
	public void deleteChatMessageByConversationId(Long conversationId, Long userId) {
		// 1. 校验消息存在
		List<AiChatMessageDO> messages = chatMessageMapper.selectListByConversationId(conversationId);
		if (CollUtil.isEmpty(messages) || ObjUtil.notEqual(messages.get(0).getUserId(), userId)) {
			throw exception(CHAT_MESSAGE_NOT_EXIST);
		}
		// 2. 执行删除
		chatMessageMapper.deleteByIds(convertList(messages, AiChatMessageDO::getId));
	}

	@Override
	public void deleteChatMessageByAdmin(Long id) {
		// 1. 校验消息存在
		AiChatMessageDO message = chatMessageMapper.selectById(id);
		if (message == null) {
			throw exception(CHAT_MESSAGE_NOT_EXIST);
		}
		// 2. 执行删除
		chatMessageMapper.deleteById(id);
	}

	@Override
	public Map<Long, Integer> getChatMessageCountMap(Collection<Long> conversationIds) {
		return chatMessageMapper.selectCountMapByConversationId(conversationIds);
	}

	@Override
	public PageResult<AiChatMessageDO> getChatMessagePage(AiChatMessagePageReqVO pageReqVO) {
		return chatMessageMapper.selectPage(pageReqVO);
	}

	@Data
	@AllArgsConstructor
	private static class ChatPrepareContext {
		private AiChatConversationDO conversation;

		private AiModelDO model;

		private List<AiKnowledgeSegmentSearchRespBO> knowledgeSegments;

		private AiWebSearchResponse webSearchResponse;

		private AiChatMessageDO userMessage;

		private AiChatMessageDO assistantMessage;

		private Prompt prompt;
	}

}
