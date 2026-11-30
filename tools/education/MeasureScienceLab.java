package com.example.domain.education;

import java.util.Arrays;

public final class MeasureScienceLab {
    private static volatile double checksum;

    public static void main(String[] args) {
        final int count = 16_000;
        var labs = ScienceLab.values();
        var input = Arrays.stream(labs).map(lab ->
            lab.getVariables().stream().map(v -> v.getValues().get(v.getStart())).toList()).toList();
        double consumed = 0;
        for (int i = 0; i < 8_000; i++) {
            int index = i % labs.length;
            consumed += labs[index].sample(input.get(index), .5).get(0).getValue();
        }
        long[] elapsed = new long[count];
        for (int i = 0; i < count; i++) {
            int index = i % labs.length;
            long started = System.nanoTime();
            var result = labs[index].sample(input.get(index), .5);
            elapsed[i] = System.nanoTime() - started;
            consumed += result.get(0).getValue();
        }
        checksum = consumed;
        Arrays.sort(elapsed);
        System.out.printf(java.util.Locale.ROOT,
            "{\"samples\":%d,\"medianNs\":%d,\"p95Ns\":%d,\"checksum\":%.2f}%n",
            count, elapsed[count / 2], elapsed[(count * 95) / 100], checksum);
    }
}
