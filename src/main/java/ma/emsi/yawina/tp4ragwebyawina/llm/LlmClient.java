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
import dev.langchain4j.rag.query.router.DefaultQueryRouter;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;

import jakarta.enterprise.context.Dependent;

import java.io.Serializable;
import java.util.List;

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

        // Modele d'embedding
        EmbeddingModel embeddingModel =
                new BgeSmallEnV15EmbeddingModel();

        // Retriever du support de cours
        ContentRetriever ragRetriever =
                createRetriever("rag.pdf", embeddingModel);

        // Retriever de la brochure EMSI
        ContentRetriever emsiRetriever =
                createRetriever("Brochure-EMSI.pdf", embeddingModel);

        // Interrogation des deux retrievers
        RetrievalAugmentor retrievalAugmentor =
                DefaultRetrievalAugmentor.builder()
                        .queryRouter(new DefaultQueryRouter(
                                ragRetriever, emsiRetriever))
                        .build();

        // Memoire de conversation
        this.chatMemory =
                MessageWindowChatMemory.withMaxMessages(20);

        // Creation de l'assistant
        this.assistant = AiServices.builder(Assistant.class)
                .chatModel(model)
                .chatMemory(chatMemory)
                .retrievalAugmentor(retrievalAugmentor)
                .build();
    }

    private ContentRetriever createRetriever(
            String fileName, EmbeddingModel embeddingModel) {

        // Chargement du document PDF
        Document document = ClassPathDocumentLoader.loadDocument(
                fileName, new ApacheTikaDocumentParser());

        // Decoupage du document
        DocumentSplitter splitter =
                DocumentSplitters.recursive(300, 30);

        List<TextSegment> segments = splitter.split(document);

        // Generation des embeddings
        List<Embedding> embeddings =
                embeddingModel.embedAll(segments).content();

        // Stockage des embeddings
        InMemoryEmbeddingStore<TextSegment> embeddingStore =
                new InMemoryEmbeddingStore<>();

        embeddingStore.addAll(embeddings, segments);

        // Creation du retriever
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