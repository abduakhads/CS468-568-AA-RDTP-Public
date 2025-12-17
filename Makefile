MVN ?= mvn
ifeq ($(wildcard ./mvnw),./mvnw)
	MVN := ./mvnw
endif

JAVA ?= java
JAR ?= target/rdtp-client-deps.jar
SKIP_TESTS ?= true
MAVEN_OPTS ?= -B
SKIP_FLAG := $(if $(filter true,$(SKIP_TESTS)),-DskipTests,)

.PHONY:  clean build package rebuild run install-deps  all

clean:
	@echo "Running clean..."
	$(MVN) $(MAVEN_OPTS) $(SKIP_FLAG) clean

build:
	@echo "Building (SKIP_TESTS=$(SKIP_TESTS))..."
	$(MVN) $(MAVEN_OPTS) $(SKIP_FLAG) package

package: build
rebuild: clean build

install-deps:
	@echo "Installing dependencies for offline use..."
	$(MVN) $(MAVEN_OPTS) $(SKIP_FLAG) dependency:go-offline

run:
	@if [ ! -f "$(JAR)" ]; then \
		echo "Artifact $(JAR) not found, building..."; \
		$(MAKE) build; \
	fi
	@# ARGS should be provided like: make run ARGS="127.0.0.1:5000 127.0.0.1:5001"
	@set -- $(ARGS); \
	if [ $$# -lt 2 ]; then \
		echo "Usage: make run ARGS=\"127.0.0.1:5000 127.0.0.1:5001\""; \
		echo "Or: make run ARGS=\"<server1> <server2>\""; \
		exit 1; \
	fi
	@echo "Running $(JAR) with args: $(ARGS)"
	$(JAVA) -jar $(JAR) $(ARGS)
