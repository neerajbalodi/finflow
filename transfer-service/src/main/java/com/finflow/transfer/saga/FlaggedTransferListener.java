package com.finflow.transfer.saga;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finflow.transfer.events.FraudFlag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * When fraud-service flags a transfer, the saga reverses it. The detector runs
 * asynchronously, after the transfer completed - so this is compensation that fires
 * on an event, not inside the original request.
 */
@Component
public class FlaggedTransferListener {

    private static final Logger log = LoggerFactory.getLogger(FlaggedTransferListener.class);

    private final TransferSagaService saga;
    private final ObjectMapper mapper;

    public FlaggedTransferListener(TransferSagaService saga, ObjectMapper mapper) {
        this.saga = saga;
        this.mapper = mapper;
    }

    @KafkaListener(topics = "transfer.flagged", groupId = "transfer-reversal")
    public void onFlagged(String message) throws Exception {
        FraudFlag flag = mapper.readValue(message, FraudFlag.class);
        log.warn("received fraud flag for transfer {}: {}", flag.transferId(), flag.reason());
        saga.reverse(UUID.fromString(flag.transferId()), "flagged by fraud: " + flag.reason());
    }
}
