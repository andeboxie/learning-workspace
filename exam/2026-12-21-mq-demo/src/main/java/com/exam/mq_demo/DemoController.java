package com.exam.mq_demo;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DemoController {
    private final LogPublisher publisher;

    public DemoController(LogPublisher p) {
        this.publisher = p;
    }

    @PostMapping("/send")
    public String send() {
        publisher.publish("CREATE", 1L, "闭卷demo");
        return "sent";
    }
}