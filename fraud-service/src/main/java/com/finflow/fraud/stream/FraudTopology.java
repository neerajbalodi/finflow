package com.finflow.fraud.stream;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.Grouped;
import org.apache.kafka.streams.kstream.KStream;
import org.apache.kafka.streams.kstream.Produced;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafkaStreams;

import java.math.BigDecimal;

/**
 * A Kafka Streams app that scores the transfer stream in real time.
 *
 *  - stateful: counts completed transfers per sender (a KTable backed by a state store)
 *  - rule: any completed transfer at or above the threshold is flagged to transfer.flagged
 *
 * transfer-service consumes transfer.flagged and reverses the transfer - so this
 * detector, running entirely after the fact, still protects the system.
 */
@Configuration
@EnableKafkaStreams
public class FraudTopology {

    private static final Logger log = LoggerFactory.getLogger(FraudTopology.class);

    private static final String SOURCE = "transfer.events";
    private static final String FLAGGED = "transfer.flagged";

    private final ObjectMapper mapper;
    private final BigDecimal amountThreshold;

    public FraudTopology(ObjectMapper mapper,
                         @Value("${fraud.amount-threshold:10000}") BigDecimal amountThreshold) {
        this.mapper = mapper;
        this.amountThreshold = amountThreshold;
    }

    @Bean
    public KStream<String, String> fraudStream(StreamsBuilder builder) {
        KStream<String, String> source = builder.stream(SOURCE, Consumed.with(Serdes.String(), Serdes.String()));

        // parse JSON -> view; keep only completed transfers
        KStream<String, TransferEventView> completed = source
                .mapValues(this::parse)
                .filter((key, view) -> view != null && "TransferCompleted".equals(view.type()));

        // --- stateful scoring: how many completed transfers has this sender made? ---
        completed
                .map((key, view) -> new org.apache.kafka.streams.KeyValue<>(view.fromAccount(), "1"))
                .groupByKey(Grouped.with(Serdes.String(), Serdes.String()))
                .count()
                .toStream()
                .foreach((sender, count) -> log.info("sender {} now has {} completed transfer(s)", sender, count));

        // --- rule: flag high-value transfers ---
        completed
                .filter((key, view) -> view.amount() != null && view.amount().compareTo(amountThreshold) >= 0)
                .mapValues(view -> toFlag(view))
                .filter((key, json) -> json != null)
                .peek((key, json) -> log.warn("FLAGGED transfer {} -> {}", key, json))
                .to(FLAGGED, Produced.with(Serdes.String(), Serdes.String()));

        return source;
    }

    private TransferEventView parse(String json) {
        try {
            return mapper.readValue(json, TransferEventView.class);
        } catch (Exception ex) {
            log.error("could not parse transfer event: {}", ex.getMessage());
            return null;
        }
    }

    private String toFlag(TransferEventView view) {
        try {
            String reason = "amount " + view.amount() + " >= threshold " + amountThreshold;
            return mapper.writeValueAsString(new FraudFlag(view.transferId(), view.amount(), reason));
        } catch (Exception ex) {
            log.error("could not serialize fraud flag: {}", ex.getMessage());
            return null;
        }
    }
}
