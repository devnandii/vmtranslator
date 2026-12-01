# VMTranslator — Tradutor VM → Assembly Hack

Este repositório contém a implementação completa do tradutor da linguagem VM para Assembly Hack, referente aos Projetos 07 e 08 do curso Nand2Tetris.

## 👥 Integrantes

- Irlanda Hildeney Oliveira Teixeira — 20250013345
- Isaque Mendonça Costa — 20250042641

## Linguagem e versão:
 Java (versão 17 ou superior).

## 📁 Estrutura

```text
vmtranslator/
├── src/main/java/
│   ├── parser/        # CommandType, Parser
│   ├── codewriter/    # CodeWriter (VM → Assembly Hack)
│   └── main/          # Main
├── src/test/java/     # testes JUnit
├── vmtranslator.bat   # atalho (Windows)
└── pom.xml
```

## 🚀 Como compilar e executar

Na raiz do projeto compile o código Java:

```
javac -encoding UTF-8 -d bin (Get-ChildItem src\main\java -Recurse -Filter *.java).FullName
```
## Execução
O programa recebe um arquivo .vm ou um diretório contendo arquivos .vm e gera um único arquivo .asm

Para traduzir um único arquivo:

```
.\vmtranslator.bat caminho\Xxx.vm
```

Gera `Xxx.asm` na mesma pasta do `.vm`.

Para traduzir um diretório inteiro (ex: FibonacciElement):
```
.\vmtranslator.bat caminho\FibonacciElement\
```

Lê todos os arquivos .vm do diretório em ordem alfabética e gera um único arquivo FibonacciElement.asm na mesma pasta. O bootstrap (SP=256, call Sys.init 0) é gerado automaticamente se houver um arquivo Sys.vm no diretório.


## 🧪 Testes automatizados
O projeto conta com testes unitários (JUnit) para as classes Parser, CodeWriter e Main.
Para executá-los:

```
mkdir lib

curl.exe -L -o lib\junit-platform-console-standalone-1.12.0.jar https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.12.0/junit-platform-console-standalone-1.12.0.jar

javac -encoding UTF-8 -d bin -cp lib\junit-platform-console-standalone-1.12.0.jar (Get-ChildItem src -Recurse -Filter *.java).FullName

java -jar lib\junit-platform-console-standalone-1.12.0.jar execute --class-path bin --scan-class-path
```

## ✅  Resultados dos Testes

### Parte 1 — Project 07

| Teste | O que exercita | Resultado |
| --- | --- | --- |
| StackArithmetic/SimpleAdd | `push constant`, `add` | ✅ |
| StackArithmetic/StackTest | aritméticos, lógicos e comparações | ✅ |
| MemoryAccess/BasicTest | `local`, `argument`, `this`, `that`, `temp` | ✅ |
| MemoryAccess/PointerTest | `pointer`, `this`, `that` | ✅ |
| MemoryAccess/StaticTest | `static` | ✅ |

A tag `parte1` marca o commit em que os cinco testes passaram.

### Parte 2 — Project 08
| Teste | O que exercita | Bootstrap | Resultado | 
| --- | --- | --- | --- |
| ProgramFlow/BasicLoop | `label`, `if-goto` | Não | ✅ |
| ProgramFlow/FibonacciSeries | `goto`, `if-goto` | Não | ✅ |  
| FunctionCalls/SimpleFunction | `function` e `return` | Não | ✅ |
| FunctionCalls/NestedCall | Chamadas aninhadas |	Indiferente| ✅  |
| FunctionCalls/FibonacciElement | Recursão e múltiplos arquivos | Sim | ✅ |
| FunctionCalls/StaticsTest | `static` separado por arquivo | Sim | ✅ |

## 🎥 Vídeo de Demonstração
O vídeo com a explicação da arquitetura, do código de call/return e a execução dos testes no CPU Emulator pode ser acessado no link abaixo:

🔗 https://drive.google.com/drive/folders/1KKx8OS_-YSVNiq6IipZ2B_k-VN_S2PDW?usp=sharing
