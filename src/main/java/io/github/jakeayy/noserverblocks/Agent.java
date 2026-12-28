package io.github.jakeayy.noserverblocks;

import java.lang.instrument.Instrumentation;

public final class Agent {
    private Agent() {
    }

    public static void premain(String args, Instrumentation instrumentation) {
        instrumentation.addTransformer(new BlocklistTransformer());
    }
}
