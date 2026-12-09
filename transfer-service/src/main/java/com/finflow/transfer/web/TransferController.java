package com.finflow.transfer.web;

import com.finflow.transfer.domain.Transfer;
import com.finflow.transfer.saga.TransferSagaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/transfers")
public class TransferController {

    private final TransferSagaService saga;

    public TransferController(TransferSagaService saga) {
        this.saga = saga;
    }

    @PostMapping
    public ResponseEntity<TransferResponse> transfer(@Valid @RequestBody TransferRequest req) {
        String currency = (req.currency() == null || req.currency().isBlank()) ? "INR" : req.currency();
        Transfer t = saga.transfer(req.fromAccountId(), req.toAccountId(), req.amount(), currency);
        return ResponseEntity
                .created(URI.create("/api/transfers/" + t.getId()))
                .body(TransferResponse.from(t));
    }

    @GetMapping("/{id}")
    public TransferResponse get(@PathVariable UUID id) {
        return TransferResponse.from(saga.find(id));
    }
}
