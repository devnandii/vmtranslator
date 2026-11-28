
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

Na raiz do projeto (PowerShell):

```
javac -encoding UTF-8 -d bin (Get-ChildItem src\main\java -Recurse -Filter *.java).FullName

.\vmtranslator.bat caminho\Xxx.vm
```

Gera `Xxx.asm` na mesma pasta do `.vm`.

## 🧪 Testes automatizados

```
mvn test
```

## ✅ Parte 1 — Project 07

| Teste | O que exercita | Resultado |
| --- | --- | --- |
| StackArithmetic/SimpleAdd | `push constant`, `add` | ✅ |
| StackArithmetic/StackTest | aritméticos, lógicos e comparações | ✅ |
| MemoryAccess/BasicTest | `local`, `argument`, `this`, `that`, `temp` | ✅ |
| MemoryAccess/PointerTest | `pointer`, `this`, `that` | ✅ |
| MemoryAccess/StaticTest | `static` | ✅ |

A tag `parte1` marca o commit em que os cinco testes passaram.