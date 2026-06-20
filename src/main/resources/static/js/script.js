const API_BASE_URL = "";

const users = {
    alice: { key: "alice", name: "Alice", userNo: 101, officeNo: 100, relation: "작성자" },
    bob: { key: "bob", name: "Bob", userNo: 102, officeNo: 100, relation: "비교 사용자" },
    charlie: { key: "charlie", name: "Charlie", userNo: 103, officeNo: 100, relation: "비교 사용자" }
};

let activeMemoId = null;
let latestMemo = null;
let latestDeleted = false;
let logs = [];
let aliceTags = [];
let userTagState = {
    alice: { personal: [], shared: [] },
    bob: { personal: [], shared: [] },
    charlie: { personal: [], shared: [] }
};
let userResults = {
    alice: { status: 0, ok: false },
    bob: { status: 0, ok: false },
    charlie: { status: 0, ok: false }
};

const $ = (selector) => document.querySelector(selector);

function createDemoJwt(user) {
    const encode = (value) => btoa(JSON.stringify(value)).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
    return `${encode({ alg: "none", typ: "JWT" })}.${encode({ auth: { u: user.userNo, o: user.officeNo } })}.demo`;
}

function nowTime() {
    return new Date().toLocaleTimeString("ko-KR", { hour12: false });
}

function addLog(method, endpoint, status, actor, description, detail = "") {
    logs = [{
        id: `${Date.now()}-${Math.random()}`,
        method,
        endpoint,
        status,
        actor,
        description,
        detail,
        time: nowTime()
    }, ...logs].slice(0, 18);
    renderLogs();
}

function renderLogs() {
    $("#logCount").textContent = logs.length;
    $("#apiLogList").innerHTML = logs.map((log) => `
        <article class="api-log-item">
            <div class="log-main">
                <span class="method ${log.method}">${log.method}</span>
                <span class="endpoint">${escapeHtml(log.endpoint)}</span>
                <span class="status-code ${log.status >= 400 || log.status === 0 ? "error" : ""}">${log.status || "ERR"}</span>
            </div>
            <time>${log.time}</time>
            <p>${log.actor}: ${escapeHtml(log.description)}${log.detail ? ` · ${escapeHtml(log.detail)}` : ""}</p>
        </article>
    `).join("");
}

function escapeHtml(value) {
    return String(value ?? "")
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#039;");
}

async function apiRequest(method, path, { user, body } = {}) {
    const headers = { "X-Demo-JWT": createDemoJwt(user) };
    const options = { method, headers };

    if (body !== undefined) {
        headers["Content-Type"] = "application/json";
        options.body = JSON.stringify(body);
    }

    try {
        const response = await fetch(`${API_BASE_URL}${path}`, options);
        const text = await response.text();
        let data = null;
        if (text) {
            try {
                data = JSON.parse(text);
            } catch {
                data = text;
            }
        }
        return { ok: response.ok, status: response.status, data, text };
    } catch (error) {
        return { ok: false, status: 0, data: null, text: error.message };
    }
}

async function callApi(method, path, { user, body, description }) {
    const response = await apiRequest(method, path, { user, body });
    const detail = response.ok ? "OK" : extractErrorDetail(response);
    addLog(method, path, response.status, user.name, description, detail);
    return response;
}

async function callApiQuiet(method, path, { user, body }) {
    return apiRequest(method, path, { user, body });
}

function extractErrorDetail(response) {
    if (response.status === 403) {
        return "Forbidden";
    }
    if (response.status === 404) {
        return "Not Found";
    }
    if (response.status === 0) {
        return response.text || "Network error";
    }
    if (response.data?.error) {
        return response.data.error;
    }
    return response.text || "Failed";
}

function buildRawText() {
    const title = $("#titleInput").value.trim() || "제목 없는 메모";
    const body = $("#bodyInput").value.trim();
    return `# ${title}${body ? `\n\n${body}` : ""}`;
}

function buildMemoPayload() {
    return {
        raw_text: buildRawText(),
        attached_file_ids: [],
        share_range_type: $("#shareRangeSelect").value,
        referencing_relation: []
    };
}

async function createMemo() {
    latestDeleted = false;
    const response = await callApi("POST", "/memos", {
        user: users.alice,
        body: buildMemoPayload(),
        description: "메모 생성"
    });

    if (response.ok && response.data?.data?.id) {
        activeMemoId = response.data.data.id;
        latestMemo = response.data.data;
        setButtonsEnabled(true);
        await refreshAllTagViews();
        await refreshPerspectives("생성 후 관점 갱신");
    }

    updateHeaderState();
}

async function updateMemo() {
    if (!activeMemoId || latestDeleted) {
        addLog("PUT", "/memos/{memoId}", 0, "Alice", "수정할 메모가 없습니다");
        return;
    }

    const response = await callApi("PUT", `/memos/${activeMemoId}`, {
        user: users.alice,
        body: buildMemoPayload(),
        description: "메모 수정"
    });

    if (response.ok) {
        latestMemo = response.data?.data || latestMemo;
        await refreshAllTagViews();
        await refreshPerspectives("수정 후 관점 갱신");
    }

    updateHeaderState();
}

async function deleteMemo() {
    if (!activeMemoId || latestDeleted) {
        addLog("DELETE", "/memos/{memoId}", 0, "Alice", "삭제할 메모가 없습니다");
        return;
    }

    const response = await callApi("DELETE", `/memos/${activeMemoId}`, {
        user: users.alice,
        description: "메모 삭제"
    });

    if (response.ok) {
        latestDeleted = true;
        setButtonsEnabled(false);
        await refreshAllTagViews();
        await refreshPerspectives("삭제 후 관점 갱신");
    }

    updateHeaderState();
}

async function refreshPerspectives(reason = "관점 새로고침") {
    if (!activeMemoId) {
        renderEmptyViews();
        return;
    }

    for (const user of [users.alice, users.bob, users.charlie]) {
        const response = await callApi("GET", `/memos/${activeMemoId}`, {
            user,
            description: reason
        });
        userResults[user.key] = response;
        renderUserView(user, response);
    }

    renderPermissionMatrix();
    await refreshAllTagViews();
    updateHeaderState();
}

async function createTag() {
    const tagName = $("#tagNameInput").value.trim();
    if (!tagName) {
        addLog("POST", "/tags", 0, "Alice", "태그 이름을 입력하세요");
        return;
    }

    const response = await callApi("POST", "/tags", {
        user: users.alice,
        body: { tag_name: tagName },
        description: `태그 생성 #${tagName}`
    });

    if (response.ok) {
        await refreshAllTagViews();
        selectLatestAliceTag(response.data?.data?.id);
    }
}

async function deleteSelectedTag() {
    const tag = selectedAliceTag();
    if (!tag) {
        addLog("DELETE", "/tags/{tagId}", 0, "Alice", "삭제할 태그가 없습니다");
        return;
    }

    const memoCount = tagMemoCount(tag);
    if (memoCount > 0) {
        addLog("DELETE", `/tags/${tag.id}`, 0, "Alice", `태그 삭제 불가: 연결된 메모 ${memoCount}건`);
        return;
    }

    const response = await callApi("DELETE", `/tags/${tag.id}`, {
        user: users.alice,
        description: `태그 삭제 #${tag.tag_name || tag.tagName}`
    });

    if (response.ok || response.status === 204) {
        await refreshAllTagViews();
    }
}

async function refreshAllTagViews() {
    for (const user of [users.alice, users.bob, users.charlie]) {
        const [personal, shared] = await Promise.all([
            callApiQuiet("GET", "/tags/personal", { user }),
            callApiQuiet("GET", "/tags/shared", { user })
        ]);
        userTagState[user.key] = {
            personal: Array.isArray(personal.data?.data) ? personal.data.data : [],
            shared: Array.isArray(shared.data?.data) ? shared.data.data : []
        };
    }

    aliceTags = userTagState.alice.personal;
    renderAliceTagSelect();
    renderTagViews();
}

function renderAliceTagSelect() {
    const select = $("#aliceTagSelect");
    const previous = select.value;
    select.innerHTML = aliceTags.length
        ? aliceTags.map((tag) => {
            const memoCount = tagMemoCount(tag);
            const suffix = memoCount > 0 ? ` · linked ${memoCount}` : " · unused";
            return `<option value="${tag.id}">#${escapeHtml(tag.tag_name || tag.tagName)} (${tag.id}${suffix})</option>`;
        }).join("")
        : '<option value="">태그 없음</option>';

    if (previous && aliceTags.some((tag) => String(tag.id) === previous)) {
        select.value = previous;
    }
    updateTagButtons();
}

function renderTagViews() {
    for (const user of [users.alice, users.bob, users.charlie]) {
        const state = userTagState[user.key];
        const el = $(`#${user.key}Tags`);
        el.innerHTML = `
            <div class="tag-view-row">
                <strong>Personal tags</strong>
                <div>${renderTagChips(state.personal)}</div>
            </div>
            <div class="tag-view-row">
                <strong>Shared tags</strong>
                <div>${renderTagChips(state.shared)}</div>
            </div>
        `;
    }
}

function renderTagChips(tags) {
    if (!tags || tags.length === 0) {
        return '<span class="muted">없음</span>';
    }
    return tags.map((tag) => `<span class="tag-chip">#${escapeHtml(tag.tag_name || tag.tagName)} <small>${tag.id}</small></span>`).join("");
}

function selectedAliceTag() {
    const id = $("#aliceTagSelect").value;
    return aliceTags.find((tag) => String(tag.id) === id) || null;
}

function tagMemoCount(tag) {
    return Number(tag?.memo_count ?? tag?.memoCount ?? 0);
}

function selectLatestAliceTag(tagId) {
    if (!tagId) {
        return;
    }
    $("#aliceTagSelect").value = String(tagId);
    updateTagButtons();
}

function updateTagButtons() {
    const tag = selectedAliceTag();
    const hasTag = Boolean(tag);
    const canDelete = hasTag && tagMemoCount(tag) === 0;
    $("#deleteTagBtn").disabled = !canDelete;
    $("#deleteTagBtn").title = !hasTag
        ? "삭제할 태그가 없습니다"
        : canDelete
            ? "연결된 메모가 없는 태그만 삭제할 수 있습니다"
            : `연결된 메모 ${tagMemoCount(tag)}건이 있어 삭제할 수 없습니다`;
    $("#insertTagBtn").disabled = !hasTag;
    $("#removeTagBtn").disabled = !hasTag;
}

function renderUserView(user, response) {
    const statusEl = $(`#${user.key}Status`);
    const viewEl = $(`#${user.key}View`);

    statusEl.className = "status-chip";

    if (latestDeleted) {
        statusEl.textContent = response.ok ? "삭제 전 캐시" : `${response.status}`;
        statusEl.classList.add(response.ok ? "success" : "denied");
        viewEl.className = "denied-card";
        viewEl.innerHTML = `
            <div class="lock-icon">🗑</div>
            <h4>삭제된 메모</h4>
            <p>Alice가 메모를 삭제했습니다. 이후 조회 결과는 백엔드 응답 기준으로 표시됩니다.</p>
            <strong>${response.status || "ERR"}</strong>
        `;
        return;
    }

    if (response.ok && response.data?.data) {
        const memo = response.data.data;
        const rawText = memo.markdown_features?.raw_text || memo.raw_text || "";
        const renderedHtml = memo.html || "";
        const shareRange = memo.share_range_type || $("#shareRangeSelect").value;
        statusEl.textContent = "조회 가능";
        statusEl.classList.add("success");
        viewEl.className = "memo-card";
        viewEl.innerHTML = `
            <div class="memo-top">
                <h4>${escapeHtml(extractTitle(rawText))}</h4>
                <span class="status-chip success">200 OK</span>
            </div>
            <div class="meta-list compact">
                <div><dt>memoId</dt><dd>${memo.id}</dd></div>
                <div><dt>공유 범위</dt><dd>${escapeHtml(shareRange)}</dd></div>
                <div><dt>작성자</dt><dd>${memo.owner_user_no ?? memo.ownerUserNo ?? "-"}</dd></div>
            </div>
            <div class="rendered-memo" data-user-key="${user.key}" data-memo-id="${memo.id}">
                ${renderedHtml || `<pre class="raw-preview">${escapeHtml(rawText)}</pre>`}
            </div>
            <p class="muted">${user.name} 권한으로 실제 조회에 성공했습니다.</p>
        `;
        prepareRenderedMemo(viewEl, user);
        return;
    }

    statusEl.textContent = response.status === 403 ? "접근 불가" : `${response.status || "오류"}`;
    statusEl.classList.add("denied");
    viewEl.className = "denied-card";
    viewEl.innerHTML = `
        <div class="lock-icon">🔒</div>
        <h4>${response.status === 403 ? "이 메모에 접근할 수 없습니다" : "조회 실패"}</h4>
        <p>${accessDeniedMessage(user)}</p>
        <strong>${response.status || "ERR"} ${response.status === 403 ? "Forbidden" : ""}</strong>
    `;
}

function extractTitle(rawText) {
    const firstHeading = rawText.split("\n").find((line) => line.startsWith("# "));
    return firstHeading ? firstHeading.replace(/^#\s+/, "") : "메모";
}

function prepareRenderedMemo(viewEl, user) {
    const checkboxes = viewEl.querySelectorAll('.rendered-memo input[type="checkbox"][data-task-list-item-id]');
    checkboxes.forEach((checkbox) => {
        if (user.key === "alice") {
            checkbox.disabled = false;
            checkbox.addEventListener("change", () => toggleTaskListItem(checkbox));
        } else {
            checkbox.disabled = true;
        }
    });
}

async function toggleTaskListItem(checkbox) {
    if (!activeMemoId || latestDeleted) {
        return;
    }

    const taskListItemId = Number(checkbox.dataset.taskListItemId);
    const checked = checkbox.checked;
    const response = await callApi("PATCH", `/memos/${activeMemoId}/task-list`, {
        user: users.alice,
        body: {
            task_list_item_id: taskListItemId,
            checked
        },
        description: `체크리스트 ${checked ? "체크" : "해제"}`
    });

    if (response.ok) {
        await refreshPerspectives("체크리스트 변경 후 관점 갱신");
    } else {
        checkbox.checked = !checked;
    }
}

function accessDeniedMessage(user) {
    const shareRange = $("#shareRangeSelect").value;
    if (shareRange === "PERSONAL") {
        return "PERSONAL 메모는 작성자 Alice만 조회할 수 있습니다.";
    }
    if (shareRange === "MENTIONED") {
        return `${user.name}는 현재 멘션 대상이 아니므로 조회할 수 없습니다.`;
    }
    return "백엔드 권한 정책에 의해 차단되었습니다.";
}

function renderPermissionMatrix() {
    const rows = [users.alice, users.bob, users.charlie].map((user) => {
        const result = userResults[user.key] || { status: 0, ok: false };
        const canRead = result.ok;
        const canWrite = user.key === "alice" && !latestDeleted && Boolean(activeMemoId);
        const relation = user.key === "alice" ? "작성자" : relationFor(user.key);
        const response = result.status ? `${result.status}${result.ok ? " OK" : ""}` : "대기";

        return `
            <tr>
                <td>${user.name}</td>
                <td>${relation}</td>
                <td>${canRead ? '<span class="ok">●</span>' : '<span class="no">●</span>'}</td>
                <td>${canWrite ? '<span class="ok">●</span>' : '<span class="no">●</span>'}</td>
                <td>${canWrite ? '<span class="ok">●</span>' : '<span class="no">●</span>'}</td>
                <td class="${result.ok ? "ok" : "no"}">${response}</td>
            </tr>
        `;
    });

    $("#permissionRows").innerHTML = rows.join("");
}

function relationFor(userKey) {
    const shareRange = $("#shareRangeSelect").value;
    if (shareRange === "EVERYONE") {
        return "공개 대상";
    }
    if (shareRange === "PERSONAL") {
        return "공유 안 됨";
    }
    if (userKey === "bob" && $("#mentionBobInput").checked) {
        return "멘션됨";
    }
    if (userKey === "charlie" && $("#mentionCharlieInput").checked) {
        return "멘션됨";
    }
    return "공유 안 됨";
}

function renderEmptyViews() {
    for (const user of [users.alice, users.bob, users.charlie]) {
        const statusEl = $(`#${user.key}Status`);
        const viewEl = $(`#${user.key}View`);
        statusEl.className = "status-chip";
        statusEl.textContent = "대기";
        viewEl.className = "memo-card empty-state";
        viewEl.innerHTML = `
            <h4>메모 없음</h4>
            <p>${user.name} 관점은 Alice가 메모를 생성한 뒤 표시됩니다.</p>
        `;
    }
    renderPermissionMatrix();
    updateHeaderState();
}

function updateHeaderState() {
    const shareRange = $("#shareRangeSelect").value;
    const mentions = [];
    if ($("#mentionBobInput").checked) mentions.push("Bob");
    if ($("#mentionCharlieInput").checked) mentions.push("Charlie");

    $("#activeMemoBadge").textContent = activeMemoId ? `memo #${activeMemoId}` : "No memo";

    if (!activeMemoId) {
        $("#flowText").textContent = "아직 메모가 생성되지 않았습니다";
        $("#stateTitle").textContent = "Alice 작업 대기 중";
        $("#stateDescription").textContent = "메모를 생성하면 세 사용자 관점이 실제 API 응답 기준으로 갱신됩니다.";
        return;
    }

    if (latestDeleted) {
        $("#flowText").textContent = `memo #${activeMemoId} 삭제됨`;
        $("#stateTitle").textContent = "Alice가 메모를 삭제했습니다";
        $("#stateDescription").textContent = "삭제 이후 Bob과 Charlie도 더 이상 메모 내용을 볼 수 없어야 합니다.";
        return;
    }

    $("#flowText").textContent = `memo #${activeMemoId} · ${shareRange}${mentions.length ? ` · mention: ${mentions.join(", ")}` : ""}`;
    $("#stateTitle").textContent = "Alice 메모 상태가 Bob, Charlie 관점에 반영됨";
    $("#stateDescription").textContent = "공유 범위나 멘션 대상을 바꿔 수정하면 Bob과 Charlie 패널이 즉시 다시 조회됩니다.";
}

function setButtonsEnabled(hasMemo) {
    $("#updateMemoBtn").disabled = !hasMemo;
    $("#deleteMemoBtn").disabled = !hasMemo;
}

function resetDemo() {
    activeMemoId = null;
    latestMemo = null;
    latestDeleted = false;
    logs = [];
    userResults = {
        alice: { status: 0, ok: false },
        bob: { status: 0, ok: false },
        charlie: { status: 0, ok: false }
    };
    setButtonsEnabled(false);
    renderLogs();
    renderEmptyViews();
}

function syncMentionControls() {
    const isMentioned = $("#shareRangeSelect").value === "MENTIONED";
    $("#mentionBobInput").disabled = !isMentioned;
    $("#mentionCharlieInput").disabled = !isMentioned;
    updateHeaderState();
    renderPermissionMatrix();
}

function mentionRegex(userNo) {
    return new RegExp(`\\s*@\\[[^\\]\\r\\n]+\\]\\(${userNo}\\)`, "g");
}

function tagRegex(tagId) {
    return new RegExp(`\\s*#\\[[^\\]\\r\\n]+\\]\\(${tagId}\\)`, "g");
}

function hasTag(tagId) {
    return tagRegex(tagId).test($("#bodyInput").value);
}

function addTagToBody(tag) {
    if (!tag || hasTag(tag.id)) {
        return;
    }

    const name = tag.tag_name || tag.tagName;
    const bodyInput = $("#bodyInput");
    const current = bodyInput.value.trimEnd();
    bodyInput.value = `${current}${current ? "\n\n" : ""}#[${name}](${tag.id})`;
}

function removeTagFromBody(tagId) {
    const bodyInput = $("#bodyInput");
    bodyInput.value = bodyInput.value
        .replace(tagRegex(tagId), "")
        .replace(/\n{3,}/g, "\n\n")
        .trim();
}

function hasMention(userNo) {
    return mentionRegex(userNo).test($("#bodyInput").value);
}

function addMentionToBody(label, userNo) {
    if (hasMention(userNo)) {
        return;
    }

    const bodyInput = $("#bodyInput");
    const current = bodyInput.value.trimEnd();
    bodyInput.value = `${current}${current ? "\n\n" : ""}@[${label}](${userNo})`;
}

function removeMentionFromBody(userNo) {
    const bodyInput = $("#bodyInput");
    bodyInput.value = bodyInput.value
        .replace(mentionRegex(userNo), "")
        .replace(/\n{3,}/g, "\n\n")
        .trim();
}

function handleMentionToggle(label, userNo, checked) {
    if (checked) {
        addMentionToBody(label, userNo);
    } else {
        removeMentionFromBody(userNo);
    }
    updateHeaderState();
    renderPermissionMatrix();
}

document.addEventListener("DOMContentLoaded", () => {
    $("#createMemoBtn").addEventListener("click", createMemo);
    $("#updateMemoBtn").addEventListener("click", updateMemo);
    $("#deleteMemoBtn").addEventListener("click", deleteMemo);
    $("#createTagBtn").addEventListener("click", createTag);
    $("#deleteTagBtn").addEventListener("click", deleteSelectedTag);
    $("#insertTagBtn").addEventListener("click", () => {
        addTagToBody(selectedAliceTag());
    });
    $("#removeTagBtn").addEventListener("click", () => {
        const tag = selectedAliceTag();
        if (tag) removeTagFromBody(tag.id);
    });
    $("#aliceTagSelect").addEventListener("change", updateTagButtons);
    $("#refreshBtn").addEventListener("click", () => refreshPerspectives("수동 새로고침"));
    $("#resetBtn").addEventListener("click", resetDemo);
    $("#shareRangeSelect").addEventListener("change", syncMentionControls);
    $("#mentionBobInput").addEventListener("change", (event) => handleMentionToggle("Bob", 102, event.target.checked));
    $("#mentionCharlieInput").addEventListener("change", (event) => handleMentionToggle("Charlie", 103, event.target.checked));

    syncMentionControls();
    if ($("#mentionBobInput").checked) {
        addMentionToBody("Bob", 102);
    }
    if ($("#mentionCharlieInput").checked) {
        addMentionToBody("Charlie", 103);
    }
    refreshAllTagViews();
    renderEmptyViews();
});
