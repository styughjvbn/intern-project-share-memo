document.addEventListener('DOMContentLoaded', () => {
    const API_BASE_URL = 'http://localhost:8080'; // From OpenAPI servers[0].url

    // --- JWT Token Management ---
    const jwtTokenInput = document.getElementById('jwt-token');
    const saveJwtBtn = document.getElementById('save-jwt-btn');

    // --- Variables to hold parsed JWT data ---
    let currentUserNo = null;
    let currentOfficeNo = null;

    // --- DOM Element for displaying user info ---
    const currentUserDisplay = document.getElementById('current-user'); // Get reference to the paragraph

    function parseJwtPayload(token) {
        if (!token) {
            return null;
        }
        try {
            // 1. Split the token into parts (Header, Payload, Signature)
            const base64Url = token.split('.')[1];
            if (!base64Url) {
                console.error("Invalid JWT: Missing payload part.");
                return null;
            }

            // 2. Decode Base64Url to Base64
            // Replace '-' with '+' and '_' with '/'
            const base64 = base64Url.replace(/-/g, '+').replace(/_/g, '/');

            // 3. Add padding if necessary (Base64 length must be multiple of 4)
            const paddedBase64 = base64.padEnd(base64.length + (4 - base64.length % 4) % 4, '=');

            // 4. Decode Base64 and parse JSON
            const jsonPayload = decodeURIComponent(atob(paddedBase64).split('').map(function (c) {
                // Handle potential UTF-8 characters in the payload
                return '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2);
            }).join(''));

            return JSON.parse(jsonPayload);

        } catch (e) {
            console.error("Failed to parse JWT:", e);
            return null; // Return null if any error occurs during parsing
        }
    }

    function updateUserInfoFromToken(token) {
        const payload = parseJwtPayload(token);
        console.log(payload)
        if (payload) {
            // Extract userNo and officeNo (adjust property names if different in your JWT)
            currentUserNo = payload.auth.u || null;
            currentOfficeNo = payload.auth.o || null;

            console.log("JWT Parsed - User Info:", {userNo: currentUserNo, officeNo: currentOfficeNo});

            // Update the display element
            if (currentUserNo !== null && currentOfficeNo !== null) {
                // Use innerHTML to keep the <strong> tag
                currentUserDisplay.innerHTML = `<strong>UserInfo:</strong> UserNo: ${currentUserNo}, OfficeNo: ${currentOfficeNo}`;
            } else {
                // Handle cases where one or both might be missing in the payload
                currentUserDisplay.innerHTML = `<strong>UserInfo:</strong> Incomplete (UserNo: ${currentUserNo ?? 'N/A'}, OfficeNo: ${currentOfficeNo ?? 'N/A'})`;
                console.warn("JWT parsed, but userNo or officeNo missing in payload:", payload);
            }

        } else {
            // Reset if token is invalid or cleared
            currentUserNo = null;
            currentOfficeNo = null;
            console.log("JWT Invalid or Cleared - User Info Reset");

            // Update the display element
            currentUserDisplay.innerHTML = '<strong>UserInfo:</strong> Not available (Token invalid/missing)';
        }
    }

    function getJwtToken() {
        return localStorage.getItem('X-Demo-JWT');
    }

    function setJwtToken(token) {
        localStorage.setItem('X-Demo-JWT', token);
        jwtTokenInput.value = token; // Update input field if set programmatically
    }

    // --- Initialization ---
    const initialToken = getJwtToken();
    if (initialToken) {
        jwtTokenInput.value = initialToken;
        updateUserInfoFromToken(initialToken); // Parse token on page load
    }


    saveJwtBtn.addEventListener('click', () => {
        const token = jwtTokenInput.value.trim();
        if (token) {
            setJwtToken(token);
            alert('JWT Token saved to localStorage.');
        } else {
            localStorage.removeItem('X-Demo-JWT');
            alert('JWT Token cleared from localStorage.');
        }
    });


    // --- Generic Authenticated Fetch Helper ---
    async function authenticatedFetch(endpoint, options = {}, isDownload = false) {
        const token = getJwtToken();
        const url = `${API_BASE_URL}${endpoint}`;

        const headers = {
            // 'Content-Type' will be set based on options.body or automatically for FormData
            ...options.headers,
        };
        if (token) {
            headers['X-Demo-JWT'] = token;
        }
        // For FormData, Content-Type is set by the browser, so don't set it manually.
        if (!(options.body instanceof FormData)) {
            headers['Content-Type'] = 'application/json';
        }


        const fetchOptions = {
            ...options,
            headers,
        };

        try {
            const response = await fetch(url, fetchOptions);

            if (!response.ok) {
                let errorData = {message: `API Error: ${response.status} ${response.statusText}`};
                try {
                    // Try to parse error response if it's JSON
                    const jsonError = await response.json();
                    if (jsonError && jsonError.meta && jsonError.meta.message) { // Assuming error details might be in meta
                        errorData.message = jsonError.meta.message;
                    } else if (jsonError && jsonError.message) {
                        errorData.message = jsonError.message;
                    }
                    errorData.details = jsonError; // Store full error response
                } catch (e) {
                    // Not a JSON error response, or failed to parse
                }
                console.error(`API Error ${response.status}:`, errorData.details || response.statusText);
                alert(errorData.message);
                return Promise.reject({status: response.status, data: errorData.details || errorData.message});
            }

            if (isDownload) { // For file downloads
                return response.blob();
            }

            // For 204 No Content or other non-JSON success responses
            const contentType = response.headers.get("content-type");
            if (response.status === 204 || !contentType || !contentType.includes("application/json")) {
                // Attempt to check if it's ApiResponse even if content-type is */*
                // The spec says responses are ApiResponse, but handle if server sends no body on 200 OK.
                // For DELETE, spec says ApiResponse but often DELETEs return 204.
                // If this API strictly adheres to ApiResponse for all 200s, this might simplify.
                const textResponse = await response.text();
                if (textResponse) {
                    try {
                        return JSON.parse(textResponse); // If it was text but valid JSON
                    } catch (e) {
                        return {meta: {}, data: {message: "Operation successful", rawResponse: textResponse}};
                    }
                }
                return {meta: {}, data: {message: "Operation successful, no content."}};
            }

            return response.json(); // Expects ApiResponse schema { meta: {}, data: ... }
        } catch (error) {
            console.error('Network or other fetch error:', error);
            alert(`Network error or problem with the request: ${error.message}`);
            return Promise.reject({status: 0, data: {message: error.message}});
        }
    }

    // --- API FUNCTIONS (Replaced Mocks) ---

    // File Asset
    async function createFileAssetAPI(file) {
        console.log(`[API REAL] POST /file-assets with file: ${file.name}`);
        const formData = new FormData();
        // The OpenAPI spec says `multipartFile` is `in: query`. This is highly unusual.
        // Standard file uploads use `multipart/form-data` in the request body.
        // Assuming `multipartFile` is the *name* of the form field.
        formData.append('multipartFile', file);

        // If `multipartFile` is truly a query parameter containing file name or something else,
        // and file is in body without a specific field name, this needs clarification.
        // For now, standard FormData approach:
        return authenticatedFetch('/file-assets', { // The spec says `parameters: [{name:"multipartFile", in:"query"}]`
            // This is confusing for a file upload. Standard is body.
            // Let's try POSTing FormData directly.
            // If the API expects filename in query and raw binary in body, that's non-standard.
            // For a standard multipart upload, query parameter is not where file goes.
            // We will use `?multipartFile=${encodeURIComponent(file.name)}` if that's really how it works
            // and put the file in body. But that's not typical.
            // Sticking to standard interpretation for now: FormData in body.
            method: 'POST',
            body: formData,
            // Content-Type is set automatically by browser for FormData
        });
    }

    async function downloadFileAssetAPI(fileAssetId) {
        console.log(`[API REAL] GET /file-assets/personal/${fileAssetId}/download`);
        return authenticatedFetch(`/file-assets/personal/${fileAssetId}/download`, {
            method: 'GET',
        }, true); // true for isDownload
    }

    async function readPersonalFileAssetInfosAPI() {
        console.log('[API REAL] GET /file-assets/personal');
        return authenticatedFetch('/file-assets/personal', {method: 'GET'});
    }

    async function deletePersonalDetachedFileAssetAPI() {
        console.log('[API REAL] DELETE /file-assets/personal/detached');
        return authenticatedFetch('/file-assets/personal/detached', {method: 'DELETE'});
    }


    // Memo
    async function createMemoAPI(memoData) { // memoData should match MemoCommandRequest
        console.log('[API REAL] POST /memos', memoData);
        return authenticatedFetch('/memos', {
            method: 'POST',
            body: JSON.stringify(memoData),
        });
    }

    async function getMemosAPI(filters = {}, pageable = {offset: 0, page_size: 10}) {
        console.log('[API REAL] GET /memos', {filters, pageable});
        const queryParams = new URLSearchParams();

        // The OpenAPI spec indicates memoQueryFilter and pageable are objects passed as query params.
        // This implies they should be JSON stringified.
        if (filters && Object.keys(filters).length > 0) {
            for (const [key, value] of Object.entries(filters)) {
                if (value != null){
                    if (Array.isArray(value)){
                        for(oneValue of value){
                            if(oneValue != null){
                                queryParams.append(key, oneValue);
                            }
                        }
                    }else{
                        queryParams.append(key, value);
                    }
                    
                }
            }
        }
        if (pageable) {
            queryParams.append('pageable', JSON.stringify(pageable));
        }

        return authenticatedFetch(`/memos?${queryParams.toString()}`, {
            method: 'GET',
        });
    }

    async function readMemoAPI(memoId) {
        console.log(`[API REAL] GET /memos/${memoId}`);
        return authenticatedFetch(`/memos/${memoId}`, {method: 'GET'});
    }

    async function updateMemoAPI(memoId, memoData) { // memoData should match MemoCommandRequest
        console.log(`[API REAL] PUT /memos/${memoId}`, memoData);
        return authenticatedFetch(`/memos/${memoId}`, {
            method: 'PUT',
            body: JSON.stringify(memoData),
        });
    }

    async function deleteMemoAPI(memoId) {
        console.log(`[API REAL] DELETE /memos/${memoId}`);
        return authenticatedFetch(`/memos/${memoId}`, {
            method: 'DELETE',
        });
    }

    // Reaction
    async function addReactionAPI(memoId, reactionData) { // reactionData: { emoji: "👍" }
        console.log(`[API REAL] PATCH /memos/${memoId}/reaction/add`, reactionData);
        return authenticatedFetch(`/memos/${memoId}/reaction/add`, {
            method: 'PATCH',
            body: JSON.stringify(reactionData),
        });
    }

    async function deleteReactionAPI(memoId, reactionData) { // reactionData: { emoji: "👍" }
        console.log(`[API REAL] PATCH /memos/${memoId}/reaction/delete`, reactionData);
        return authenticatedFetch(`/memos/${memoId}/reaction/delete`, {
            method: 'PATCH',
            body: JSON.stringify(reactionData),
        });
    }

    //TaskListItem
    async function toggleTaskListItem(memoId, taskListItem) { 
        console.log(`[API REAL] PATCH /memos/${memoId}/task-list`, taskListItem);
        return authenticatedFetch(`/memos/${memoId}/task-list`, {
            method: 'PATCH',
            body: JSON.stringify(taskListItem),
        });
    }

    // Tag
    async function createTagAPI(tagData) { // tagData: { tag_name: "MyTag" } (TagCommandRequest)
        console.log('[API REAL] POST /tags', tagData);
        // OpenAPI TagCommandRequest only has tag_name. Type (personal/shared) is not part of this request.
        // The backend likely handles this based on user or other context.
        return authenticatedFetch('/tags', {
            method: 'POST',
            body: JSON.stringify(tagData), // { "tag_name": "..." }
        });
    }

    async function updateTagAPI(tagId, tagData) { // tagData: { tag_name: "UpdatedName" }
        console.log(`[API REAL] PUT /tags/${tagId}`, tagData);
        return authenticatedFetch(`/tags/${tagId}`, {
            method: 'PUT',
            body: JSON.stringify(tagData),
        });
    }

    async function getPersonalTagsAPI() {
        console.log('[API REAL] GET /tags/personal');
        return authenticatedFetch('/tags/personal', {method: 'GET'});
    }

    async function getSharedTagsAPI() {
        console.log('[API REAL] GET /tags/shared');
        return authenticatedFetch('/tags/shared', {method: 'GET'});
    }

    async function deleteTagAPI(tagId) {
        console.log(`[API REAL] DELETE /tags/${tagId}`);
        return authenticatedFetch(`/tags/${tagId}`, {
            method: 'DELETE',
        });
    }

    // --- UI Elements (Copied from previous script, ensure they are correct) ---
    const createMemoForm = document.getElementById('create-memo-form');
    const memoRawTextEl = document.getElementById('memo-raw-text');
    const memoFileAssetEl = document.getElementById('memo-file-asset');
    const simulateUploadBtn = document.getElementById('simulate-upload-btn'); // Name reflects mock, but behavior changes
    const attachedFileIdsDisplayEl = document.getElementById('attached-file-ids-display');
    const memoShareRangeEl = document.getElementById('memo-share-range');
    const memoReferencingEl = document.getElementById('memo-referencing');
    let tempAttachedFileIds = [];

    const createPersonalTagForm = document.getElementById('create-personal-tag-form');
    const personalTagNameEl = document.getElementById('personal-tag-name');
    const personalTagsListEl = document.getElementById('personal-tags-list');
    const sharedTagsListEl = document.getElementById('shared-tags-list');
    
    const accessibleMemosListEl = document.getElementById('accessible-memos-list');
    
    const myMemosTagFilterEl = document.getElementById('my-memos-tag-filter');
    const accessibleMemosKeywordFilterEl = document.getElementById('accessible-memos-keyword-filter');
    const accessibleMemosTagFilterEl = document.getElementById('accessible-memos-tag-filter');
    const accessibleMemosHasTaskListFilterEl = document.getElementById('accessible-memos-has-task-list-filter');
    const accessibleMemosIsTaskAllCompletedFilterEl = document.getElementById('accessible-memos-is-task-all-completed-filter');
    const accessibleMemosHasCodeBlockFilterEl = document.getElementById('accessible-memos-has-code-block-filter');
    const accessibleMemosHasLinkFilterEl = document.getElementById('accessible-memos-has-link-filter');
    const applyAccessibleMemosFilterBtn = document.getElementById('apply-accessible-memos-filter');

    // --- RENDER FUNCTIONS (Adjust to use response.data) ---
    function renderMemoItem(memo) { // memo is now the object from response.data
        const item = document.createElement('div');
        item.classList.add('memo-item');
        item.dataset.id = memo.id; // Assuming 'id' is a direct property of memo in response.data
        if(memo.owner_user_no === currentUserNo){
            item.classList.add('my-memo-item');
        }


        // Extract tags from raw_text (this client-side parsing can remain)
        // API might return tags associated with memo, prefer that if available.
        // For now, using client-parsed.

        let filesHtml = '';
        if (memo.attached_file_assets && memo.attached_file_assets.length > 0) {
            // To display file names, we'd need to fetch file asset info or have it in memo object
            // For simplicity, just showing IDs for now or assuming memo object contains file names.
            // The demo previously relied on a local `fileAssets` array.
            // A real app might include basic file info in the memo response.
            filesHtml = memo.attached_file_assets.map(file_asset => {
                // If memo object contains more file info, use it here
                // For now, just making a downloadable link by ID
                return `<span class="file-link"><a href="#" data-file-id="${file_asset.id}" data-file-name="${file_asset.file_name}" class="download-link">FileID: ${file_asset.id} FileName: ${file_asset.file_name}</a></span>`;
            }).join(' ');
        }

        let referencedByMemoHtml = '';
        if (memo.referenced_by_memo_ids.length > 0) {
            referencedByMemoHtml = memo.referenced_by_memo_ids.map(memo_id => {
                return `<a href="#" data-target-memo-id="${memo_id}" class="ref-memo-link">${memo_id}</a>`;
            }).join(' ');
        }

        let referencingMemoHtml = '';
        if (memo.referencing_memo_ids.length > 0) {
            referencingMemoHtml = memo.referencing_memo_ids.map(memo_id => {
                return `<a href="#" data-target-memo-id="${memo_id}" class="ref-memo-link">${memo_id}</a>`;
            }).join(' ');
        }

        let reactionsHtml = '';
        if (memo.reactions && Array.isArray(memo.reactions)) {
            // 1. Count emoji occurrences
            const emojiCounts = memo.reactions.reduce((counts, reaction) => {
                const emoji = reaction.emoji; // Get the emoji from the current reaction object
                counts[emoji] = (counts[emoji] || 0) + 1; // Increment count for this emoji, initialize to 1 if first time
                return counts; // Return the updated counts object for the next iteration
            }, {}); // Start with an empty object {} as the initial value for counts

            // 2. Generate HTML string
            // emojiCounts will look like: { '😂': 2, '👍': 1, ... } (example)
            for (const emoji in emojiCounts) {
                const count = emojiCounts[emoji];
                reactionsHtml += `<span class="emoji-count">${emoji} ${count}</span> `; // Use count variable
            }
        }


        const EMOJI_OPTIONS = ['👍', '❤️', '😂', '🎉', '😢', '🔥'];
        reactionButtonsHtml = EMOJI_OPTIONS.map(emoji => {
            // 현재 사용자가 이 emoji로 반응했는지 확인
            // memo.reactions가 배열인지 먼저 확인
            const hasReacted = memo.reactions && Array.isArray(memo.reactions)
                ? memo.reactions.some(reaction => reaction.user_no === currentUserNo && reaction.emoji === emoji)
                : false; // reactions가 없거나 배열이 아니면 false

            // 반응 상태에 따라 클래스와 액션 결정
            const activeClass = hasReacted ? 'active' : '';
            const action = hasReacted ? 'delete-reaction' : 'add-reaction';

            // 버튼 HTML 생성
            return `<button class="emoji-btn ${activeClass}" data-emoji="${emoji}" data-action="${action}">${emoji}</button>`;
        }).join('');


        // Properties like owner, createdAt, etc. should come from the memo object from API.
        // Assuming `memo.owner_user_no` or similar for owner.
        // Assuming `memo.created_at_iso_8601_format` or similar.
        item.innerHTML = `
            <h4>Memo ID: ${memo.id} (Owner: ${memo.owner_user_no || 'N/A'}) ${memo.owner_user_no === currentUserNo ? "It's mine!" : ''} </h4> 
            <div class="meta">
                <span>Created: ${new Date(memo.created_at || memo.create_date || Date.now()).toLocaleString()}</span>
                <span>Updated: ${new Date(memo.updated_at || memo.update_date || Date.now()).toLocaleString()}</span>
                 ${memo.owner_user_no === currentUserNo ?
            `<span>Scope: </span>
             <select class="scope-dropdown" data-memo-id="${memo.id}" data-current-scope="${memo.share_range_type || ''}">
                 <option value="PERSONAL" ${memo.share_range_type === 'PERSONAL' ? 'selected' : ''}>PERSONAL</option>
                 <option value="MENTIONED" ${memo.share_range_type === 'MENTIONED' ? 'selected' : ''}>MENTIONED</option>
                 <option value="EVERYONE" ${memo.share_range_type === 'EVERYONE' ? 'selected' : ''}>EVERYONE</option>
                 </select>` :
            `<span>Scope: ${memo.share_range_type || 'N/A'}</span>`
        }
            </div>
            <pre>${memo.markdown_features.raw_text || ''}</pre>
            <div class="rendered_html">${memo.html || ""}</div>
            ${memo.tags.length > 0 ? `<div class="tags"><svg xmlns="http://www.w3.org/2000/svg" width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" class="lucide lucide-hash w-4 h-auto shrink-0 mr-1 text-gray-400 dark:text-gray-500"><line x1="4" x2="20" y1="9" y2="9"></line><line x1="4" x2="20" y1="15" y2="15"></line><line x1="10" x2="8" y1="3" y2="21"></line><line x1="16" x2="14" y1="3" y2="21"></line></svg><strong>Tags: </strong> ${memo.tags.map(tag => `<span class="tag">name: ${tag.tag_name}, id: ${tag.id}, owner_user_no: ${tag.owner_user_no}, office_no: ${tag.office_no}</span>`).join(' ')}</div>` : ''}
${referencedByMemoHtml ? `<div class="ref_memos"><svg xmlns="http://www.w3.org/2000/svg" width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" class="lucide lucide-milestone w-3 h-auto shrink-0 opacity-70"><path d="M12 13v8"></path><path d="M12 3v3"></path><path d="M4 6a1 1 0 0 0-1 1v5a1 1 0 0 0 1 1h13a2 2 0 0 0 1.152-.365l3.424-2.317a1 1 0 0 0 0-1.635l-3.424-2.318A2 2 0 0 0 17 6z"></path>  </svg><strong>Referenced By:</strong> ${referencedByMemoHtml}</div>` : ''}
${referencingMemoHtml ? `<div class="ref_memos"><svg xmlns="http://www.w3.org/2000/svg" width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" class="lucide lucide-link w-3 h-auto shrink-0 opacity-70"><path d="M10 13a5 5 0 0 0 7.54.54l3-3a5 5 0 0 0-7.07-7.07l-1.72 1.71"></path><path d="M14 11a5 5 0 0 0-7.54-.54l-3 3a5 5 0 0 0 7.07 7.07l1.71-1.71"></path>  </svg><strong>Referencing:</strong> ${referencingMemoHtml}</div>` : ''}
${filesHtml ? `<div class="files"><strong>Files:</strong> ${filesHtml}</div>` : ''}
            <div class="reactions"><svg xmlns="http://www.w3.org/2000/svg" width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" class="lucide lucide-smile-plus w-4 h-4 mx-auto text-gray-500 dark:text-gray-400"><path d="M22 11v1a10 10 0 1 1-9-10"></path><path d="M8 14s1.5 2 4 2 4-2 4-2"></path><line x1="9" x2="9.01" y1="9" y2="9"></line><line x1="15" x2="15.01" y1="9" y2="9"></line><path d="M16 5h6"></path><path d="M19 2v6"></path></svg>
                <strong>Reactions:</strong> ${reactionsHtml || 'None'}
                <div class="reaction-controls">${reactionButtonsHtml}</div>
            </div>
            <div class="actions">
                <button class="action-btn" data-action="view-details">View Raw</button>
                ${(memo.owner_user_no === currentUserNo) ? `<button class="delete-btn" data-action="delete-memo">Delete Memo</button>` : ''}
                </div>
        `;

        if (memo.owner_user_no !== currentUserNo){
            item.querySelectorAll('input[type="checkbox"][data-task-list-item-id]').forEach(input => {
                input.disabled = true;
            });
        }

        
        //taskListItemToggle addEventListener
        item.addEventListener('click', function (event) {
            const target = event.target;
            if (target.type === 'checkbox' && target.hasAttribute('data-task-list-item-id')) {
                // 체크박스에 대한 이벤트 핸들러 함수를 여기에 작성합니다.
                const taskId = target.getAttribute('data-task-list-item-id');
                console.log(`체크박스가 클릭됨 - ID: ${taskId}, 상태: ${target.checked}`);

                if (memo.owner_user_no !== currentUserNo){

                }
                
                toggleTaskListItem(memo.id, {"task_list_item_id": taskId, "checked": target.checked})
                    .then(r => refreshAllData())

            }
        });

        //scope dropdown addEventListener
        item.addEventListener('change', async function(event) {
            const target = event.target;

            if (target.classList.contains('scope-dropdown')) {
                const memoId = target.dataset.memoId;
                const newScope = target.value;
                const currentScope = target.dataset.currentScope;
                console.log(memoId, newScope, currentScope)
                if (newScope !== currentScope) {
                    memo.share_range_type = newScope;
                    updateMemoAPI(memoId, {
                        "raw_text": memo.markdown_features.raw_text,
                        "attached_file_ids":memo.has_file?memo.attached_file_assets:[],
                        "share_range_type" :newScope,
                        "referencing_relation":memo.referencing_memo_ids
                    }).then(r => loadAndRenderAccessibleMemos());
                }
            }
        });
        
        // Placeholder CURRENT_USER_ID_FROM_SOMEWHERE would be needed for reaction active state and delete button logic.
        // It could be fetched from a /me endpoint or assumed after login. For demo, might be hardcoded or from JWT.
        return item;
    }

    function renderMemos(listEl, memoData) { // memoData is the full ApiResponse
        listEl.innerHTML = '';
        const memos = memoData.data; // Data is an array of memos
        if (!memos || memos.length === 0) {
            listEl.innerHTML = '<p>No memos found.</p>';
            return;
        }
        memos.forEach(memo => {
            listEl.appendChild(renderMemoItem(memo));
        });
        // Pagination info can be extracted from memoData.meta.page
        // console.log("Pagination info:", memoData.meta.page);
    }


    async function loadAndRenderAccessibleMemos() {
        const filters = {
            keyword: accessibleMemosKeywordFilterEl.value || undefined,
            tagIds: accessibleMemosTagFilterEl.value ? [parseInt(accessibleMemosTagFilterEl.value)] : undefined,
            hasTaskList: accessibleMemosHasTaskListFilterEl.checked ? true : undefined,
            isTaskAllCompleted: accessibleMemosIsTaskAllCompletedFilterEl.checked ? true : undefined,
            hasCodeBlock: accessibleMemosHasCodeBlockFilterEl.checked ? true : undefined,
            hasLink: accessibleMemosHasLinkFilterEl.checked ? true : undefined,
        };
        const pageable = {offset: 0, page_size: 10};
        try {
            const response = await getMemosAPI(filters, pageable);
            renderMemos(accessibleMemosListEl, response);
        } catch (error) {
            accessibleMemosListEl.innerHTML = `<p class="error">Failed to load memos: ${error.data?.message || error.message || 'Unknown error'}</p>`;
        }
    }

    function renderTags(listEl, tagApiResponse, isPersonal) {
        listEl.innerHTML = '';
        const tags = tagApiResponse.data; // Data is an array of tags

        if (isPersonal) {
            myMemosTagFilterEl.innerHTML = '<option value="">모든 태그</option>';
            accessibleMemosTagFilterEl.innerHTML = '<option value="">모든 태그</option>';
        }

        if (!tags || tags.length === 0) {
            listEl.innerHTML = `<li>No ${isPersonal ? 'personal' : 'shared'} tags.</li>`;
            return;
        }
        tags.forEach(tag => { // tag object structure from API, e.g., { id, tag_name, ... }
            const li = document.createElement('li');
            li.textContent = `#${tag.tag_name} (ID: ${tag.id}) (MemoCount: ${tag.memo_count})`;
            if (isPersonal) { // Only allow deleting personal tags for simplicity
                const deleteBtn = document.createElement('button');
                deleteBtn.textContent = 'Delete';
                if (tag.memo_count!==0){
                    deleteBtn.disabled = true;
                }
                deleteBtn.classList.add('delete-btn');
                if (tag.memo_count===0){
                    deleteBtn.onclick = () => handleDeleteTag(tag.id);
                }
                li.appendChild(deleteBtn);
            }
            listEl.appendChild(li);

            // Populate filter dropdowns
            const option = document.createElement('option');
            option.value = tag.id; // Use tag ID for filtering if API expects tag_ids
            option.textContent = `#${tag.tag_name}`;
            if (!Array.from(myMemosTagFilterEl.options).find(o => o.value === tag.id.toString())) {
                myMemosTagFilterEl.add(option.cloneNode(true));
                accessibleMemosTagFilterEl.add(option.cloneNode(true));
            }
        });
    }

    async function loadAndRenderPersonalTags() {
        try {
            const response = await getPersonalTagsAPI();
            renderTags(personalTagsListEl, response, true);
        } catch (error) {
            personalTagsListEl.innerHTML = `<li><p class="error">Failed to load personal tags: ${error.data?.message || error.message}</p></li>`;
        }
    }

    async function loadAndRenderSharedTags() {
        try {
            const response = await getSharedTagsAPI();
            renderTags(sharedTagsListEl, response, false);
        } catch (error) {
            sharedTagsListEl.innerHTML = `<li><p class="error">Failed to load shared tags: ${error.data?.message || error.message}</p></li>`;
        }
    }


    async function refreshAllData() {
        await loadAndRenderAccessibleMemos();
        await loadAndRenderPersonalTags();
        await loadAndRenderSharedTags();
    }

    // --- EVENT HANDLERS ---
    simulateUploadBtn.addEventListener('click', async () => { // Changed name from mock
        const fileInput = memoFileAssetEl;
        if (fileInput.files.length > 0) {
            const file = fileInput.files[0];
            try {
                const response = await createFileAssetAPI(file); // API response is { meta, data: { id, name, ...}}
                if (response.data && response.data.id) { // Assuming file ID is in response.data.id
                    tempAttachedFileIds.push(response.data.id);
                    attachedFileIdsDisplayEl.textContent = tempAttachedFileIds.join(', ');
                    alert(`File "${response.data.name || file.name}" uploaded with ID: ${response.data.id}`);
                    memoFileAssetEl.value = ''; // Clear file input
                } else {
                    alert('File upload failed. No ID returned.');
                }
            } catch (error) {
                // Error already alerted by authenticatedFetch
                console.error('File upload process error:', error);
            }
        } else {
            alert('Please select a file first.');
        }
    });

    createMemoForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        const memoData = { // Matches MemoCommandRequest
            raw_text: memoRawTextEl.value,
            attached_file_ids: tempAttachedFileIds.length > 0 ? tempAttachedFileIds : [], // Omit if empty
            share_range_type: memoShareRangeEl.value,
            referencing_relation: memoReferencingEl.value ? memoReferencingEl.value.split(',').map(id => parseInt(id.trim())).filter(id => !isNaN(id)) : []
        };

        try {
            await createMemoAPI(memoData);
            alert('Memo created successfully!');
            createMemoForm.reset();
            attachedFileIdsDisplayEl.textContent = '없음';
            tempAttachedFileIds = [];
            refreshAllData();
        } catch (error) {
            // Error already alerted
        }
    });

    createPersonalTagForm.addEventListener('submit', async (e) => {
        e.preventDefault();
        const tagName = personalTagNameEl.value.trim();
        if (tagName) {
            try {
                // TagCommandRequest only needs tag_name
                await createTagAPI({tag_name: tagName});
                alert('Personal tag created successfully!');
                personalTagNameEl.value = '';
                loadAndRenderPersonalTags();
            } catch (error) {
                // Error already alerted
            }
        }
    });

    async function handleDeleteTag(tagId) {
        if (confirm(`Are you sure you want to delete tag ID ${tagId}?`)) {
            try {
                await deleteTagAPI(tagId);
                alert(`Tag ${tagId} deleted.`);
                loadAndRenderPersonalTags(); // Refresh personal tags
                loadAndRenderSharedTags(); // Refresh shared tags as well if one was deleted from there
            } catch (error) {
                // Error already alerted
            }
        }
    }

    // Event delegation for memo actions
    document.body.addEventListener('click', async function (event) {
        const target = event.target;
        const memoItem = target.closest('.memo-item');

        if (target.matches('button[data-action="view-details"]')) {
            if (memoItem) {
                const memoId = parseInt(memoItem.dataset.id);
                try {
                    const response = await readMemoAPI(memoId);
                    alert('Raw Memo Data:\n' + JSON.stringify(response.data, null, 2));
                } catch (error) { /* already handled */
                }
            }
        }

        if (memoItem) {
            const memoId = parseInt(memoItem.dataset.id);

            if (target.matches('button[data-action="delete-memo"]')) {
                if (confirm(`Are you sure you want to delete memo ID ${memoId}?`)) {
                    try {
                        await deleteMemoAPI(memoId);
                        alert(`Memo ${memoId} deleted.`);
                        refreshAllData();
                    } catch (error) { /* already handled */
                    }
                }
            }
            
            if (target.matches('button.emoji-btn')) {
                const emoji = target.dataset.emoji;
                const action = target.dataset.action;
                const reactionData = {emoji: emoji}; // ReactionCommandRequest
                try {
                    if (action === 'add-reaction') {
                        await addReactionAPI(memoId, reactionData);
                    } else if (action === 'delete-reaction') {
                        await deleteReactionAPI(memoId, reactionData);
                    }
                    refreshAllData(); // Refresh to show updated reactions
                } catch (error) { /* already handled */
                }
            }

            if (target.matches('a.ref-memo-link')) {
                event.preventDefault();
                const memoId = target.dataset.targetMemoId;
                const targetElement = document.querySelector(`div[data-id="${memoId}"]`);

                if (targetElement) {
                    targetElement.scrollIntoView({ behavior: 'smooth' });
                } else {
                    console.error(`data-id="${targetId}"인 div 요소를 찾을 수 없습니다.`);
                }
            }
            
            if (target.matches('a.download-link')) {
                event.preventDefault();
                const fileAssetId = target.dataset.fileId;
                try {
                    const blob = await downloadFileAssetAPI(fileAssetId);
                    // Create a link and click it to trigger download
                    const link = document.createElement('a');
                    link.href = URL.createObjectURL(blob);
                    // Extract filename from Content-Disposition header
                    link.download = target.dataset.fileName; // Default filename

                    document.body.appendChild(link);
                    link.click();
                    document.body.removeChild(link);
                    URL.revokeObjectURL(link.href);
                } catch (error) {
                    // Error already alerted
                    console.error('Download failed for file ID:', fileAssetId, error);
                }
            }
        }
    });
    
    applyAccessibleMemosFilterBtn.addEventListener('click', loadAndRenderAccessibleMemos);

    // --- INITIAL LOAD ---
    // Remove mock sample data loading
    // loadInitialSampleData(); // This was for mock data

    // Initial data load from API
    refreshAllData();
});