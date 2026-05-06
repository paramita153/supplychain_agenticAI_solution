package com.example.test.infrastructure.rag;

import java.util.List;

import com.example.test.domain.model.DelayCase;

/**
 * Interface for vector store client implementations
 * Used for similarity search of historical delay cases
 */
public interface VectorStoreClient {
    
    /**
     * Search for similar delay cases using semantic similarity
     * 
     * @param query the search query (e.g., shipment description or issue)
     * @param k the number of top results to return
     * @return list of similar delay cases
     */
    List<DelayCase> search(String query, int k);
}
