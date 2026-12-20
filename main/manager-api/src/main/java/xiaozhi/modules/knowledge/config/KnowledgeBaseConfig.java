package xiaozhi.modules.knowledge.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import xiaozhi.modules.knowledge.rag.KnowledgeBaseAdapterFactory;

/**
 * Knowledge Bank Configuration Category
 * Configure knowledge base relatedBean
 */
@Configuration
public class KnowledgeBaseConfig {

    /**
     * ProvisionKnowledgeBaseAdapterFactoryYes.BeanExamples
     * @return KnowledgeBaseAdapterFactoryExamples
     */
    @Bean
    public KnowledgeBaseAdapterFactory knowledgeBaseAdapterFactory() {
        return new KnowledgeBaseAdapterFactory();
    }
}