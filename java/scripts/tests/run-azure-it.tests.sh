#!/usr/bin/env bash
set -eu

source_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)
fixture=$(mktemp -d "${TMPDIR:-/tmp}/azure-it-runner-test.XXXXXXXX")
cleanup() {
    local run report
    for run in "$fixture/app/worker/target/azure-it-reports"/run.*; do
        [[ -d "$run" ]] || continue
        for report in PostgresAzureIT BlobAzureIT ServiceBusAzureIT; do
            rm -f -- "$run/reports/TEST-com.microsoft.migration.assets.worker.azureit.$report.xml"
        done
        rmdir "$run/reports" "$run" 2>/dev/null || true
    done
    rm -f -- "$fixture/app/scripts/run-azure-it.sh" "$fixture/app/mvnw" "$fixture/app/azure.yaml" \
        "$fixture/app/worker/pom.xml" "$fixture/scripts/use-java.sh" "$fixture/bin/az" "$fixture/bin/azd" \
        "$fixture/maven-called" "$fixture/result"
    rmdir "$fixture/app/worker/target/azure-it-reports" "$fixture/app/worker/target" "$fixture/app/worker" \
        "$fixture/app/scripts" "$fixture/app" "$fixture/scripts" "$fixture/bin" "$fixture" 2>/dev/null || true
}
trap cleanup EXIT
mkdir -p "$fixture/app/scripts" "$fixture/app/worker" "$fixture/scripts" "$fixture/bin"
cp "$source_dir/run-azure-it.sh" "$fixture/app/scripts/run-azure-it.sh"
printf '<project><id>azure-it</id></project>\n' > "$fixture/app/worker/pom.xml"
printf 'name: mock\n' > "$fixture/app/azure.yaml"
printf 'return 0\n' > "$fixture/scripts/use-java.sh"

cat > "$fixture/bin/az" <<'EOF'
#!/usr/bin/env bash
[[ "${SCENARIO:-}" != lookup-failure ]] || exit 1
case "$4" in
    user.type) echo user ;;
    user.name) echo operator@example.com ;;
    id) echo test-subscription ;;
    *) exit 1 ;;
esac
EOF
cat > "$fixture/bin/azd" <<'EOF'
#!/usr/bin/env bash
case "$3" in
    AZURE_SUBSCRIPTION_ID) [[ "${SCENARIO:-}" == subscription-mismatch ]] && echo other || echo test-subscription ;;
    AZURE_RESOURCE_GROUP) echo test-group ;;
    AZURE_IT_PG_HOST) echo test.postgres.database.azure.com ;;
    AZURE_IT_PG_DATABASE) echo assets ;;
    AZURE_IT_BLOB_ENDPOINT) echo https://teststorage.blob.core.windows.net ;;
    AZURE_IT_BLOB_CONTAINER) echo assets ;;
    AZURE_IT_SERVICEBUS_NAMESPACE|AZURE_IT_APP_SERVICEBUS_NAMESPACE) echo test-servicebus ;;
    AZURE_IT_SERVICEBUS_QUEUE) [[ "${SCENARIO:-}" == queue-collision ]] && echo app-queue || echo test-queue ;;
    AZURE_IT_APP_SERVICEBUS_QUEUE) echo app-queue ;;
    *) exit 1 ;;
esac
EOF
cat > "$fixture/app/mvnw" <<'EOF'
#!/usr/bin/env bash
touch "$FIXTURE/maven-called"
[[ "$SCENARIO" != maven-failure ]] || exit 1
for arg in "$@"; do case "$arg" in -Dazure.it.report.dir=*) reports="${arg#*=}" ;; esac; done
mkdir -p "$reports"
for name in PostgresAzureIT BlobAzureIT ServiceBusAzureIT; do
    [[ "$SCENARIO" != missing-report || "$name" != BlobAzureIT ]] || continue
    skipped=0
    [[ "$SCENARIO" != skipped-report || "$name" != BlobAzureIT ]] || skipped=1
    printf '<testsuite tests="1" failures="0" errors="0" skipped="%s"></testsuite>\n' "$skipped" > "$reports/TEST-com.microsoft.migration.assets.worker.azureit.$name.xml"
done
EOF
chmod +x "$fixture/bin/az" "$fixture/bin/azd" "$fixture/app/mvnw"
export FIXTURE="$fixture" PATH="$fixture/bin:$PATH"
unset CI
cd "$fixture/app"
source ./scripts/run-azure-it.sh

run_case() {
    local scenario="$1" input="$2" expected="$3" should_call="$4" result=0
    rm -f -- "$fixture/maven-called"
    export SCENARIO="$scenario"
    if [[ "$scenario" == noninteractive || "$scenario" == ci ]]; then
        ait_interactive() { [[ -z "${CI+x}" && -t 0 && -t 1 ]]; }
    else
        ait_interactive() { return 0; }
    fi
    if [[ "$scenario" == ci ]]; then export CI=1; else unset CI; fi
    ait_main <<< "$input" > "$fixture/result" 2>&1 || result=$?
    if [[ "$expected" == pass && "$result" -ne 0 ]] || [[ "$expected" == fail && "$result" -eq 0 ]]; then
        printf '[FAIL] %s: unexpected exit %s\n' "$scenario" "$result" >&2
        cat "$fixture/result" >&2
        exit 1
    fi
    if [[ "$should_call" == yes && ! -f "$fixture/maven-called" ]] || [[ "$should_call" == no && -f "$fixture/maven-called" ]]; then
        printf '[FAIL] %s: unexpected Maven invocation\n' "$scenario" >&2
        cat "$fixture/result" >&2
        exit 1
    fi
    printf '[PASS] %s\n' "$scenario"
}

run_case noninteractive RUN fail no
run_case ci RUN fail no
run_case lookup-failure RUN fail no
run_case subscription-mismatch RUN fail no
run_case queue-collision RUN fail no
run_case denied NO fail no
run_case maven-failure RUN fail yes
run_case missing-report RUN fail yes
run_case skipped-report RUN fail yes
run_case success RUN pass yes
