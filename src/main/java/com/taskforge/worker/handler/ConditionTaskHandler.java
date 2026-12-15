package com.taskforge.worker.handler;

import com.taskforge.common.model.TaskType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.math.BigDecimal;

@Component
@Slf4j
public class ConditionTaskHandler implements TaskHandler {

    @Override
    public TaskType getSupportedType() {
        return TaskType.CONDITION;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> input) {
        var totalAmount = new BigDecimal(String.valueOf(input.get("totalAmount")));
        var threshold = new BigDecimal(String.valueOf(input.getOrDefault("threshold", 10000)));
        boolean passed = totalAmount.compareTo(threshold) >= 0;
        String branch = passed ? "Threshold Passed" : "Flag for Review";

        log.info("Condition evaluated: totalAmount=${} >= threshold=${} => branch={}", totalAmount, threshold, branch);

        Map<String, Object> output = new HashMap<>(input);
        output.put("conditionResult", passed);
        output.put("branch", branch);
        output.put("selectedBranch", branch);
        output.put("threshold", threshold);
        output.put("totalAmount", totalAmount);

        return output;
    }
}
