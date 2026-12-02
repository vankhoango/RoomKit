
#!/usr/bin/env bash

set -euo pipefail

# ==================================================
# Workspace preparation
# ==================================================

echo "========================================"
echo "Preparing RoomKit Linux workspace"
echo "========================================"

find /workspace -mindepth 1 -maxdepth 1 \
    -exec rm -rf -- {} +

tar -C /source \
    --exclude='.git' \
    --exclude='.gradle' \
    --exclude='.idea' \
    --exclude='.kotlin' \
    --exclude='.cxx' \
    --exclude='.externalNativeBuild' \
    --exclude='build' \
    --exclude='artifacts' \
    --exclude='local.properties' \
    --exclude='*.jks' \
    --exclude='*.keystore' \
    --exclude='*.p12' \
    --exclude='*.pfx' \
    --exclude='*.gpg' \
    --exclude='*.asc' \
    --exclude='.env' \
    --exclude='.env.*' \
    -cf - . | tar -C /workspace -xf -

cd /workspace

sed -i 's/\r$//' gradlew

chmod +x gradlew

echo "Workspace ready."
echo "Android SDK: ${ANDROID_HOME}"
echo "Gradle cache: ${GRADLE_USER_HOME}"
echo "CI job: ${CI_JOB:-interactive}"

# ==================================================
# Artifact collection helpers
# ==================================================

prepare_artifact_directory() {
    local destination="$1"

    mkdir -p "${destination}" || return 1

    find "${destination}" \
        -mindepth 1 \
        -maxdepth 1 \
        -exec rm -rf -- {} + || return 1
}

copy_artifact() {
    local source="$1"
    local destination="$2"

    if [[ -e "${source}" ]]; then
        cp -a "${source}" "${destination}/" || return 1
    fi

    return 0
}

# ==================================================
# Compiler artifacts
# ==================================================

collect_compiler_artifacts() {
    local destination="/artifacts/compiler"
    local status=0

    mkdir -p "${destination}" || return 1

    copy_artifact \
        "roomkit-compiler/build/reports" \
        "${destination}" || status=1

    copy_artifact \
        "roomkit-compiler/build/test-results" \
        "${destination}" || status=1

    return "${status}"
}

# ==================================================
# Android artifacts
# ==================================================

collect_android_artifacts() {
    local destination="/artifacts/android"
    local status=0

    mkdir -p "${destination}" || return 1

    copy_artifact \
        "roomkit-sample/build/outputs" \
        "${destination}" || status=1

    copy_artifact \
        "/tmp/apk-badging.txt" \
        "${destination}" || status=1

    return "${status}"
}

# ==================================================
# Maven publication artifacts
# ==================================================

collect_publication_artifacts() {
    local destination="/artifacts/publication"

    mkdir -p "${destination}" || return 1

    copy_artifact \
        "build/roomkit-repository" \
        "${destination}" || return 1
}

# ==================================================
# Prepare artifact destinations
# ==================================================

case "${CI_JOB:-}" in
    ci)
        prepare_artifact_directory "/artifacts/compiler"
        prepare_artifact_directory "/artifacts/android"
        prepare_artifact_directory "/artifacts/publication"
        ;;

    compiler)
        prepare_artifact_directory "/artifacts/compiler"
        ;;

    android)
        prepare_artifact_directory "/artifacts/android"
        ;;

    publication)
        prepare_artifact_directory "/artifacts/publication"
        ;;
esac

# ==================================================
# Collect artifacts for the selected CI job
# ==================================================

collect_artifacts() {
    local status=0

    case "${CI_JOB:-}" in
        ci)
            collect_publication_artifacts || status=1
            collect_compiler_artifacts || status=1
            collect_android_artifacts || status=1
            ;;

        compiler)
            collect_compiler_artifacts || status=1
            ;;

        android)
            collect_android_artifacts || status=1
            ;;

        publication)
            collect_publication_artifacts || status=1
            ;;
    esac

    return "${status}"
}

# ==================================================
# Execute the requested command
# ==================================================

echo "========================================"
echo "Executing RoomKit job"
echo "========================================"

started_at=$(date +%s)

set +e

"$@"

status=$?

set -e

# ==================================================
# Collect artifacts even when the build fails
# ==================================================

if [[ -n "${CI_JOB:-}" ]]; then
    echo "========================================"
    echo "Collecting RoomKit build artifacts"
    echo "========================================"

    artifact_status=0

    collect_artifacts || artifact_status=$?

    if [[ "${artifact_status}" -ne 0 ]]; then
        echo "Artifact collection failed."

        if [[ "${status}" -eq 0 ]]; then
            status="${artifact_status}"
        fi
    fi
fi

# ==================================================
# Final execution summary
# ==================================================

finished_at=$(date +%s)
elapsed=$((finished_at - started_at))

hours=$((elapsed / 3600))
minutes=$(((elapsed % 3600) / 60))
seconds=$((elapsed % 60))

echo "========================================"
echo "RoomKit execution summary"
echo "========================================"

echo "Job: ${CI_JOB:-interactive}"

printf "Duration: %02d:%02d:%02d\n" \
    "${hours}" "${minutes}" "${seconds}"

echo "Exit code: ${status}"

if [[ "${status}" -eq 0 ]]; then
    echo "RESULT: SUCCESS"
else
    echo "RESULT: FAILED"
fi

echo "========================================"

exit "${status}"
