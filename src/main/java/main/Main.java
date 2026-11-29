package main;

import codewriter.CodeWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import parser.Parser;

/** Ponto de entrada: traduz um arquivo .vm para .asm. */
public final class Main {

    private Main() { }

    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Uso: vmtranslator <arquivo.vm>");
            System.exit(2);
        }
        try {
            Path output = translate(Paths.get(args[0]));
            System.out.println("Gerado: " + output);
        } catch (IllegalArgumentException | IOException e) {
            System.err.println("Erro: " + e.getMessage());
            System.exit(1);
        }
    }

    /** Traduz o arquivo e devolve o caminho do .asm gerado. */
    public static Path translate(Path input) throws IOException {
        String name = input.getFileName().toString();
        if (!name.endsWith(".vm")) {
            throw new IllegalArgumentException("a entrada deve ser um arquivo .vm: " + input);
        }
        if (!Files.isRegularFile(input)) {
            throw new IllegalArgumentException("arquivo não encontrado: " + input);
        }

        String baseName = name.substring(0, name.length() - 3);        // Xxx.vm -> Xxx
        Path output = input.resolveSibling(baseName + ".asm");          // mesma pasta

        Parser parser = new Parser(input);
        try (CodeWriter writer = new CodeWriter(output)) {
            writer.setFileName(baseName);                               // prefixo dos static
            while (parser.hasMoreCommands()) {
                parser.advance();
                switch (parser.commandType()) {
                    case C_ARITHMETIC -> writer.writeArithmetic(parser.arg1());
                    case C_PUSH -> writer.writePush(parser.arg1(), parser.arg2());
                    case C_POP -> writer.writePop(parser.arg1(), parser.arg2());
                    case C_LABEL -> writer.writeLabel(parser.arg1());
                    case C_GOTO -> writer.writeGoto(parser.arg1());
                    case C_IF -> writer.writeIf(parser.arg1());
                }
            }
        } catch (RuntimeException e) {
            Files.deleteIfExists(output);   // não deixa um .asm incompleto para trás
            throw e;
        }
        return output;
    }
}