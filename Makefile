JAVAC = javac
JAVA = java
FLAGS = -encoding UTF-8

.PHONY: all run test test-integracao clean

all:
	mkdir -p build
	$(JAVAC) $(FLAGS) -d build src/*.java src/ast/*.java testes/*.java

run: all
	$(JAVA) -cp build src.Main

test: all
	$(JAVA) -cp build testes.TesteLexico
	$(JAVA) -cp build testes.TesteCompilador
	$(JAVA) -cp build testes.TesteIntegracao

test-integracao: all
	$(JAVA) -cp build testes.TesteIntegracao

clean:
	rm -rf build saida.s programa
