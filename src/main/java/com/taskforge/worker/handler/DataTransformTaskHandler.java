package com.taskforge.worker.handler;

import com.taskforge.common.model.TaskType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.math.BigDecimal;

@Component
@Slf4j
public class DataTransformTaskHandler implements TaskHandler {

    @Override
    public TaskType getSupportedType() {
        return TaskType.DATA_TRANSFORM;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> input) {
        var totalAmount = new BigDecimal(String.valueOf(input.get("totalAmount")));
        Map<String, Object> output = new HashMap<>(input);
        output.put("status", "TRANSFORMED");
        output.put("totalAmount", totalAmount);
        return output;
    }
}
