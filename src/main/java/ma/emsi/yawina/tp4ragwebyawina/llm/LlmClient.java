
package ma.emsi.yawina.tp4ragwebyawina.llm;

import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.google.genai.GoogleGenAiChatModel;
import dev.langchain4j.service.AiServices;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.loader.ClassPathDocumentLoader;
import dev.langchain4j.data.document.parser.apache.tika.ApacheTikaDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;

import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.bgesmallenv15.BgeSmallEnV15EmbeddingModel;

import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.RetrievalAugmentor;

import dev.langchain4j.rag.query.transformer.QueryTransformer;
import dev.langchain4j.rag.query.transformer.CompressingQueryTransformer;

import dev.langchain4j.rag.query.router.QueryRouter;
import dev.langchain4j.rag.query.router.LanguageModelQueryRouter;

import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;

import jakarta.enterprise.context.Dependent;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Dependent
public class LlmClient implements Serializable {

    private String systemRole;
    private Assistant assistant;
    private ChatMemory chatMemory;

    public LlmClient() {

        String apiKey = System.getenv("GEMINI_KEY");

        ChatModel model = GoogleGenAiChatModel.builder()
                .apiKey(apiKey)
                .modelName("gemini-3.5-flash-lite")
                .logRequests(true)
                .logResponses(true)
                .build();

        EmbeddingModel embeddingModel =
                new BgeSmallEnV15EmbeddingModel();

        // Création des retrievers pour les deux PDF
        ContentRetriever ragRetriever =
                createRetriever("rag.pdf", embeddingModel);

        ContentRetriever emsiRetriever =
                createRetriever("Brochure-EMSI.pdf", embeddingModel);

        // Fonctionnalité 1 : transformation des questions
        QueryTransformer queryTransformer =
                CompressingQueryTransformer.builder()
                        .chatModel(model)
                        .build();

        // Fonctionnalité 2 : routage intelligent
        Map<ContentRetriever, String> descriptions = Map.of(
                ragRetriever,
                "Support de cours sur le RAG, le fine-tuning et les modèles de langage.",
                emsiRetriever,
                "Brochure de l'EMSI : formations, filières, admissions et présentation de l'école."
        );

        QueryRouter queryRouter =
                new LanguageModelQueryRouter(model, descriptions);

        // Configuration du RAG avec les deux fonctionnalités
        RetrievalAugmentor retrievalAugmentor =
                DefaultRetrievalAugmentor.builder()
                        .queryTransformer(queryTransformer)
                        .queryRouter(queryRouter)
                        .build();

        // Mémoire de conversation
        this.chatMemory =
                MessageWindowChatMemory.withMaxMessages(20);

        // Création de l'assistant
        this.assistant = AiServices.builder(Assistant.class)
                .chatModel(model)
                .chatMemory(chatMemory)
                .retrievalAugmentor(retrievalAugmentor)
                .build();
    }

    private ContentRetriever createRetriever(
            String fileName, EmbeddingModel embeddingModel) {

        Document document = ClassPathDocumentLoader.loadDocument(
                fileName,
                new ApacheTikaDocumentParser()
        );

        DocumentSplitter splitter =
                DocumentSplitters.recursive(300, 30);

        List<TextSegment> segments = splitter.split(document);

        List<Embedding> embeddings =
                embeddingModel.embedAll(segments).content();

        InMemoryEmbeddingStore<TextSegment> embeddingStore =
                new InMemoryEmbeddingStore<>();

        embeddingStore.addAll(embeddings, segments);

        return EmbeddingStoreContentRetriever.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .maxResults(2)
                .minScore(0.5)
                .build();
    }

    public void setSystemRole(String systemRole) {
        this.systemRole = systemRole;
        chatMemory.clear();
        chatMemory.add(SystemMessage.from(systemRole));
    }

    public String chat(String prompt) {
        return assistant.chat(prompt);
    }
}
