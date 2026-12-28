package io.github.jakeayy.noserverblocks;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class AgentTest {
    static Stream<String> libraries() {
        return Arrays.stream(System.getProperty("minecraftLibraries").split(File.pathSeparator));
    }

    @ParameterizedTest
    @MethodSource("libraries")
    void blocksWithoutAgent(String library) throws Exception {
        assertEquals("downloads=1 blocked=true", probe(library));
    }

    @ParameterizedTest
    @MethodSource("libraries")
    void doesNothingWithAgent(String library) throws Exception {
        assertEquals("downloads=0 blocked=false",
                probe(library, "-javaagent:" + System.getProperty("agentJar")));
    }

    private static String probe(String library, String... jvmArgs) throws Exception {
        List<String> command = new ArrayList<>();
        command.add(System.getProperty("probeJava"));
        command.addAll(Arrays.asList(jvmArgs));
        command.add("-cp");
        command.add(library + File.pathSeparator + System.getProperty("java.class.path"));
        command.add(Probe.class.getName());

        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        List<String> output;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            output = reader.lines().collect(Collectors.toList());
        }
        assertEquals(0, process.waitFor(), () -> String.join("\n", output));
        return output.get(output.size() - 1);
    }
}
