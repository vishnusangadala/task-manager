package com.eulerity.taskmanager.ai;

public interface LlmClient {

    LlmResponse complete(LlmRequest request);
}