package org.jeecg.modules.wms.ai.chat.controller;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.system.util.JwtUtil;
import org.jeecg.common.util.AssertUtils;
import org.jeecg.common.util.UUIDGenerator;
import org.jeecg.common.util.oConvertUtils;
import org.jeecg.modules.airag.app.entity.AiragApp;
import org.jeecg.modules.airag.app.service.IAiragAppService;
import org.jeecg.modules.airag.app.vo.ChatSendParams;
import org.jeecg.modules.airag.common.vo.event.EventData;
import org.jeecg.modules.airag.common.vo.event.EventMessageData;
import org.jeecg.modules.wms.ai.chat.tools.WmsInventoryTools;
import org.jeecg.modules.wms.ai.chat.util.VectorDistanceUtils;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.document.Document;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY;

@RequiredArgsConstructor
@RestController
@RequestMapping("/ai")
public class ChatController {

    @Resource(name = "chatClientOpenAi") //使用openai
    //@Resource(name = "chatClientOllama") //使用ollama
    public  ChatClient chatClient;

    @Resource
    private OpenAiEmbeddingModel openAiEmbeddingModel;

    @Resource(name = "pgVectorStore")
    private VectorStore pgVectorStore;

    @Autowired
    public IAiragAppService airagAppService;

    @Autowired
    private WmsInventoryTools wmsInventoryTools;
    
    // 请求方式和路径不要改动，将来要与前端联调
    // 注意看返回值，是Flux<String>，也就是流式结果，响应类型为text/html;charset=UTF-8避免乱码
    @RequestMapping(value = "/chat", produces = "text/html;charset=UTF-8")
    public Flux<String> chat(String prompt) {
        return chatClient
                .prompt(prompt)
                .stream() // 流式调用
                .content();
    }
    /**
     * 获取questionAnswerAdvisor 对象
     * @param knowIds 知识库ids
     * @return
     */
    private QuestionAnswerAdvisor getQuestionAnswerAdvisor(List<String>  knowIds){
        StringBuffer expression = new StringBuffer();
        Iterator<String> iterator = knowIds.iterator();
        //通过下边迭代器拼接字符串 最终拼接字符串为：knowledgeId == 'xx' || knowledgeId == 'yy || ...'
        while (iterator.hasNext()){
            String knowId = iterator.next();
            expression.append("knowledgeId == '" + knowId + "'");
            if(iterator.hasNext()){
                expression.append(" || ");
            }
        }

        QuestionAnswerAdvisor questionAnswerAdvisor = new QuestionAnswerAdvisor(
                pgVectorStore, // 向量库
                SearchRequest.builder() // 向量检索的请求参数
                        .similarityThreshold(0.5d) // 相似度阈值
                        .filterExpression(expression.toString())
                        .topK(2) // 返回的文档片段数量
                        .build()
        );
        return questionAnswerAdvisor;

    }

    @RequestMapping(value = "/chat/send")
    public SseEmitter send(@RequestBody ChatSendParams chatSendParams, HttpServletRequest httpRequest) {
        AssertUtils.assertNotEmpty("参数异常", chatSendParams);
        String userMessage = chatSendParams.getContent();
        AssertUtils.assertNotEmpty("至少发送一条消息", userMessage);
        //获取当前用户
        String username = getUsername(httpRequest);
        chatSendParams.setUsername( username);
        // 获取会话信息
        String conversationId = chatSendParams.getConversationId();
        String topicId = oConvertUtils.getString(chatSendParams.getTopicId(), UUIDGenerator.generate());
        chatSendParams.setTopicId(topicId);

        // 每次会话都生成一个新的,用来缓存emitter
        String requestId = UUIDGenerator.generate();

        SseEmitter emitter = new SseEmitter(-0L);
        // 发送初始思考提示消息
        try {
            // 发送 "> " 消息
            sendMessage(emitter, conversationId, topicId, requestId, "> ","MESSAGE");

            // 发送 "\n> " 消息
            sendMessage(emitter, conversationId, topicId, requestId, "\n> ","MESSAGE");

        } catch (IOException e) {
            emitter.completeWithError(e);
            return emitter;
        }
        Flux<String> flux = null;
        //准备传入参数
        String chatSendParamsJson = JSON.toJSONString(chatSendParams);
        // 获取app信息
        AiragApp app = null;
        //知识库ids
        List<String> knowIds = null;
        if (oConvertUtils.isNotEmpty(chatSendParams.getAppId())) {
            app = airagAppService.getById(chatSendParams.getAppId());
            knowIds = app.getKnowIds();
        }
        if(app != null){
            //系统提示词
            String systemMessage = app.getPrompt();

            if(knowIds != null && knowIds.size() > 0){

                //获取questionAnswerAdvisor
                QuestionAnswerAdvisor questionAnswerAdvisor = getQuestionAnswerAdvisor(knowIds);
                flux = chatClient
                        .prompt()
                        .user(chatSendParams.getContent())
                        .system(systemMessage)
                        .advisors(a->a.param(CHAT_MEMORY_CONVERSATION_ID_KEY,chatSendParamsJson))
                        .advisors(questionAnswerAdvisor)
                        .tools(wmsInventoryTools)
                        .stream()
                        .content();
            }else{
                flux = chatClient
                        .prompt()
                        .user(chatSendParams.getContent())
                        .system(systemMessage)
                        .advisors(a->a.param(CHAT_MEMORY_CONVERSATION_ID_KEY,chatSendParamsJson))
                        .stream()
                        .content();
            }


        }else{
            flux = chatClient
                    .prompt()
                    .user(chatSendParams.getContent())
                    .advisors(a->a.param(CHAT_MEMORY_CONVERSATION_ID_KEY,chatSendParamsJson))
                    .stream()
                    .content();
        }


        /**
         * 是否正在思考
         */
        AtomicBoolean isThinking = new AtomicBoolean(false);
        flux.subscribe(
                data -> {
                    try {
                        // 兼容推理模型
                        if ("<think>".equals(data)) {
                            isThinking.set(true);
                            data = "> ";
                        }
                        if ("</think>".equals(data)) {
                            isThinking.set(false);
                            data = "\n\n";
                        }
                        if (isThinking.get()) {
                            if (null != data && data.contains("\n")) {
                                data = "\n> ";
                            }
                        }

                        sendMessage(emitter, conversationId, topicId, requestId, data,"MESSAGE");

                    } catch (IOException e) {
                        emitter.completeWithError(e);
                    }
                },
                error -> {
                    try {
                        // 错误响应
                        sendMessage(emitter, conversationId, topicId, requestId, error.getMessage(),"ERROR");
                    } catch (IOException ioException) {
                        emitter.completeWithError(ioException);
                    }
                },
                () -> {
                    try {
                        // 发送结束消息两次
                        sendEndMessage(emitter, conversationId, topicId, requestId);
                        sendEndMessage(emitter, conversationId, topicId, requestId);
                    } catch (IOException e) {
                        emitter.completeWithError(e);
                    }
                }
        );

        return emitter;
    }

    /**
     * 发送SSE消息事件
     *
     * @param emitter        SSE发射器
     * @param conversationId 会话id
     * @param topicId        主题id
     * @param requestId      请求id
     * @param message        消息内容
     * @param event          事件类型，如 MESSAGE、ERROR
     */
    private void sendMessage(SseEmitter emitter, String conversationId, String topicId, String requestId,
                             String message, String event) throws IOException {
        EventData eventData = new EventData(requestId, null, event, conversationId, topicId);
        EventMessageData messageData = EventMessageData.builder()
                .message(message)
                .build();
        eventData.setData(messageData);
        emitter.send(SseEmitter.event().data(JSONObject.toJSONString(eventData)));
    }

    /**
     * 从请求中获取当前登录用户名
     *
     * @param httpRequest 当前请求
     * @return 用户名，获取失败时返回 null
     */
    private String getUsername(HttpServletRequest httpRequest) {
        try {
            return JwtUtil.getUserNameByToken(httpRequest);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 发送消息结束事件
     *
     * @param emitter        SSE发射器
     * @param conversationId 会话id
     * @param topicId        主题id
     * @param requestId      请求id
     */
    private void sendEndMessage(SseEmitter emitter, String conversationId, String topicId, String requestId) throws IOException {
        EventData eventData = new EventData(requestId, null, EventData.EVENT_MESSAGE_END, conversationId, topicId);
        emitter.send(SseEmitter.event().data(JSONObject.toJSONString(eventData)));
    }

//    @RequestMapping("/chat")
//    public String chat(String prompt) {
//        return chatClient
//                .prompt(prompt) // 传入user提示词
//                .call() // 同步请求，会等待AI全部输出完才返回结果
//                .content(); //返回响应内容
//    }
@GetMapping(value = "/embedtest")
public String embedtest(String query,String t1,String t2) throws IOException {
    StringBuilder sb = new StringBuilder();
    sb.append("query: "+ query);
    sb.append("</br>");
    // 先将查询文本向量化
    float[] queryVector = openAiEmbeddingModel.embed(query);
    sb.append("query向量: "+ arrayToString(queryVector));
    sb.append("</br>");
    sb.append("==================================");
    sb.append("</br>");
    sb.append("t1: "+ t1);
    sb.append("</br>");
    float[] embed1 = openAiEmbeddingModel.embed(t1);
    sb.append("t1向量: "+arrayToString(embed1));
    sb.append("</br>");
    sb.append("相似度,比较比较欧氏距离: "+  VectorDistanceUtils.euclideanDistance(queryVector, embed1));
    sb.append("</br>");
    sb.append("相似度,比较比较余弦距离: "+  VectorDistanceUtils.cosineDistance(queryVector, embed1));
    sb.append("</br>");
    sb.append("==================================");
    sb.append("</br>");
    sb.append("t2: "+ t2);
    sb.append("</br>");
    float[] embed2 = openAiEmbeddingModel.embed(t2);
    sb.append("t2向量: "+ arrayToString(embed2));
    sb.append("</br>");
    sb.append("相似度,比较比较欧氏距离: "+  VectorDistanceUtils.euclideanDistance(queryVector, embed2));
    sb.append("</br>");
    sb.append("相似度,比较比较余弦距离: "+  VectorDistanceUtils.cosineDistance(queryVector, embed2));

    //向向量数据库写入
    //创建document
    Document document = new Document(t1);
    Document document2 = new Document(t2);
    List<Document> documentList=new ArrayList<>();
    documentList.add(document);
    documentList.add(document2);
    pgVectorStore.add(documentList);
    return sb.toString();
}

    /**
     * 5.7.1 删除文档
     * 根据文档id删除向量库中该文档的所有向量片段(分片)
     *
     * @param docIds 文档id，多个用英文逗号分隔
     * @return 处理结果
     */
    @GetMapping(value = "/deleteDoc")
    public String deleteDoc(@RequestParam("docIds") String docIds) {
        AssertUtils.assertNotEmpty("请选择要删除的文档", docIds);
        // 支持批量删除
        List<String> docIdList = Arrays.asList(docIds.split(","));
        // 构建过滤条件：docId in (xxx, yyy, ...)
        FilterExpressionBuilder b = new FilterExpressionBuilder();
        pgVectorStore.delete(b.in("docId", docIdList.toArray()).build());
        return "删除文档成功，共处理文档id：" + docIds;
    }

    /**
     * 5.7.2 删除知识库
     * 根据知识库id删除向量库中该知识库下的所有文档向量片段
     *
     * @param knowledgeId 知识库id
     * @return 处理结果
     */
    @GetMapping(value = "/deleteKnowledge")
    public String deleteKnowledge(@RequestParam("knowledgeId") String knowledgeId) {
        AssertUtils.assertNotEmpty("请选择要删除的知识库", knowledgeId);
        // 构建过滤条件：knowledgeId == 'xxx'
        FilterExpressionBuilder b = new FilterExpressionBuilder();
        pgVectorStore.delete(b.eq("knowledgeId", knowledgeId).build());
        return "删除知识库成功，知识库id：" + knowledgeId;
    }

    // 辅助方法：将float数组格式化为字符串
    private String arrayToString(float[] array) {
        if (array == null) return "null";
        if (array.length == 0) return "[]";

        StringBuilder sb = new StringBuilder();
        sb.append("[");

        // 限制显示长度，避免输出过长的向量
        int limit = Math.min(array.length, 10); // 只显示前10个元素
        for (int i = 0; i < limit; i++) {
            sb.append(String.format("%.6f", array[i]));
            if (i < limit - 1) {
                sb.append(", ");
            }
        }

        if (array.length > limit) {
            sb.append(", ... (").append(array.length).append(" dimensions)");
        }

        sb.append("]");
        return sb.toString();


    }
}