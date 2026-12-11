
JAVAC := javac
JAVA := java
SRC := src
BUILD := build
MAIN := src.Main
SOURCES := $(wildcard $(SRC)/*.java)

.PHONY: all compile run clean

all: compile

compile:
	@mkdir -p $(BUILD)
	$(JAVAC) -encoding UTF-8 -d $(BUILD) $(SOURCES)

run: compile
	$(JAVA) -cp $(BUILD) $(MAIN) $(ARGS)

clean:
	rm -rf $(BUILD)

.PHONY: test
test: compile
	$(JAVAC) -encoding UTF-8 -cp $(BUILD) -d $(BUILD) testes/TesteLexico.java
	$(JAVA) -cp $(BUILD) testes.TesteLexico
