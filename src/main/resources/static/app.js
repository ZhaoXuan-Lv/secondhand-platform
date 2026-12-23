// 前台单页：hash 路由 + fetch 调 /api，登录态靠同源 Cookie（JSESSIONID）
const appEl = document.getElementById('app');
const headerEl = document.getElementById('header');

let currentUser = null;
let categories = [];
const homeState = { keyword: '', categoryId: '', sort: '', page: 1 };
const orderState = { role: 'buyer', status: '' };

// 把要插入 innerHTML 的文本做 HTML 转义，防止 XSS
function esc(value) {
    return String(value ?? '').replace(/[&<>"']/g, c => (
        { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]
    ));
}

function money(value) {
    return '¥' + Number(value).toFixed(2);
}

function parseImages(images) {
    try {
        const arr = typeof images === 'string' ? JSON.parse(images || '[]') : (images || []);
        return Array.isArray(arr) ? arr : [];
    } catch (e) {
        return [];
    }
}

function coverHtml(images, small = false) {
    const arr = parseImages(images);
    const cls = 'cover' + (small ? ' small' : '');
    if (arr.length) {
        return `<div class="${cls}"><img src="${esc(arr[0])}" alt="商品图片"></div>`;
    }
    return `<div class="${cls} placeholder">暂无图片</div>`;
}

// 统一请求封装：成功返回 { code: 0, data } 里的 data，失败抛出后端返回的 message
async function api(method, path, body) {
    const options = { method, headers: {}, credentials: 'same-origin' };
    if (body !== undefined) {
        options.headers['Content-Type'] = 'application/json';
        options.body = JSON.stringify(body);
    }
    const res = await fetch(path, options);
    let json = null;
    try {
        json = await res.json();
    } catch (e) { /* 非 JSON 响应 */ }
    if (!res.ok) {
        const message = (json && json.message) || `请求失败 (${res.status})`;
        const err = new Error(message);
        err.status = res.status;
        throw err;
    }
    return json ? json.data : null;
}

let toastTimer = null;
function toast(message, type = '') {
    const el = document.getElementById('toast');
    el.textContent = message;
    el.className = 'toast show ' + type;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { el.className = 'toast'; }, 2600);
}

function renderHeader() {
    headerEl.innerHTML = `
      <div class="topbar container">
        <a class="brand" href="#/">校园二手</a>
        <nav class="nav">
          <a href="#/">首页</a>
          <a href="#/publish">发布</a>
          <a href="#/cart">购物车</a>
          <a href="#/orders">订单</a>
          <a href="#/myproducts">我的发布</a>
        </nav>
        <div class="userbox">
          ${currentUser
            ? `<span class="who">${esc(currentUser.nickname || currentUser.username)}</span>
               <button class="link-btn" id="logoutBtn">退出</button>`
            : `<a class="btn small" href="#/login">登录 / 注册</a>`}
        </div>
      </div>`;
    const btn = document.getElementById('logoutBtn');
    if (btn) {
        btn.onclick = async () => {
            try { await api('POST', '/api/auth/logout'); } catch (e) { /* ignore */ }
            currentUser = null;
            renderHeader();
            toast('已退出登录');
            location.hash = '#/';
        };
    }
}

function requireLogin() {
    if (!currentUser) {
        toast('请先登录', 'error');
        location.hash = '#/login';
        return false;
    }
    return true;
}

/* ---------- 首页 ---------- */
async function renderHome() {
    const params = new URLSearchParams();
    if (homeState.keyword) params.set('keyword', homeState.keyword);
    if (homeState.categoryId) params.set('categoryId', homeState.categoryId);
    if (homeState.sort) params.set('sort', homeState.sort);
    params.set('page', homeState.page);
    params.set('size', 12);

    const data = await api('GET', '/api/products?' + params.toString());
    const list = data.list || [];

    appEl.innerHTML = `
      <section class="hero">
        <h1>校园二手交易平台</h1>
        <p>放心的校园闲置流转：搜索 · 分类 · 下单 · 评价</p>
      </section>
      <form id="searchForm" class="toolbar">
        <input id="keywordInput" placeholder="搜索商品标题 / 描述" value="${esc(homeState.keyword)}">
        <select id="categorySelect">
          <option value="">全部分类</option>
          ${categories.map(c => `<option value="${c.id}" ${String(c.id) === String(homeState.categoryId) ? 'selected' : ''}>${esc(c.name)}</option>`).join('')}
        </select>
        <select id="sortSelect">
          <option value="">最新发布</option>
          <option value="price_asc" ${homeState.sort === 'price_asc' ? 'selected' : ''}>价格从低到高</option>
          <option value="price_desc" ${homeState.sort === 'price_desc' ? 'selected' : ''}>价格从高到低</option>
          <option value="hot" ${homeState.sort === 'hot' ? 'selected' : ''}>浏览最多</option>
        </select>
        <button type="submit">搜索</button>
      </form>
      ${list.length ? `<div class="grid">${list.map(p => `
        <a class="card" href="#/product/${p.id}">
          ${coverHtml(p.images)}
          <div class="card-body">
            <div class="card-title">${esc(p.title)}</div>
            <div class="price">${money(p.price)}</div>
            <div class="meta">
              <span>${esc(p.categoryName || '未分类')}</span>
              <span>${esc(p.sellerName || '')}</span>
              <span>浏览 ${p.viewCount ?? 0}</span>
            </div>
          </div>
        </a>`).join('')}</div>
      <div class="pager">
        <button class="outline small" id="prevPage" ${data.page <= 1 ? 'disabled' : ''}>上一页</button>
        <span class="muted">第 ${data.page} / ${Math.max(data.pages, 1)} 页 · 共 ${data.total} 件</span>
        <button class="outline small" id="nextPage" ${data.page >= data.pages ? 'disabled' : ''}>下一页</button>
      </div>`
      : `<div class="empty">没有找到商品，换个关键词试试～</div>`}`;

    document.getElementById('searchForm').onsubmit = (e) => {
        e.preventDefault();
        homeState.keyword = document.getElementById('keywordInput').value.trim();
        homeState.categoryId = document.getElementById('categorySelect').value;
        homeState.sort = document.getElementById('sortSelect').value;
        homeState.page = 1;
        renderHome();
    };
    const prev = document.getElementById('prevPage');
    const next = document.getElementById('nextPage');
    if (prev) prev.onclick = () => { homeState.page--; renderHome(); };
    if (next) next.onclick = () => { homeState.page++; renderHome(); };
}

/* ---------- 商品详情 ---------- */
async function renderDetail(id) {
    if (!id) { location.hash = '#/'; return; }
    const [product, comments] = await Promise.all([
        api('GET', `/api/products/${id}`),
        api('GET', `/api/products/${id}/comments`).catch(() => [])
    ]);
    const images = parseImages(product.images);
    const statusText = product.status === 0 ? '在售' : (product.status === 1 ? '已售出' : (product.status === 2 ? '已下架' : '已删除'));
    const statusClass = product.status === 0 ? 'ok' : (product.status === 1 ? 'sold' : 'off');

    appEl.innerHTML = `
      <p><a class="muted" href="#/">← 返回首页</a></p>
      <div class="panel detail">
        <div>
          <div class="detail-cover">${images.length ? `<img src="${esc(images[0])}" alt="商品图片">` : '暂无图片'}</div>
          ${images.length > 1 ? `<div class="meta" style="margin-top:8px">${images.map(u => `<a href="${esc(u)}" target="_blank" rel="noopener">图 ${images.indexOf(u) + 1}</a>`).join(' ')}</div>` : ''}
        </div>
        <div>
          <h1>${esc(product.title)}</h1>
          <p class="price">${money(product.price)} ${product.originalPrice ? `<span class="muted" style="font-size:13px;text-decoration:line-through">原价 ${money(product.originalPrice)}</span>` : ''}</p>
          <p>
            <span class="badge ${statusClass}">${statusText}</span>
            <span class="badge">${esc(product.categoryName || '未分类')}</span>
          </p>
          <p class="muted">卖家：${esc(product.sellerName || '')} · 浏览 ${product.viewCount ?? 0} · 库存 ${product.stock ?? 0}</p>
          <p style="white-space:pre-wrap">${esc(product.description || '卖家很懒，什么都没写。')}</p>
          <div class="qty-row">
            <label class="muted">数量</label>
            <input id="qtyInput" type="number" min="1" max="${product.stock ?? 1}" value="1">
            <button id="addCartBtn" ${product.status !== 0 || product.stock <= 0 ? 'disabled' : ''}>加入购物车</button>
            <button id="buyBtn" class="danger" ${product.status !== 0 || product.stock <= 0 ? 'disabled' : ''}>立即下单</button>
          </div>
          ${currentUser && currentUser.id === product.userId ? `
            <div class="order-actions">
              <a class="btn outline small" href="#/edit/${product.id}">编辑商品</a>
              ${product.status === 0
                ? `<button class="small outline" id="delistBtn">下架</button>`
                : (product.status === 2 ? `<button class="small outline" id="relistBtn">重新上架</button>` : '')}
            </div>` : ''}
        </div>
      </div>
      <div class="panel">
        <h3 style="margin-top:0">商品评价（${comments.length}）</h3>
        ${comments.length ? comments.map(c => `
          <div class="comment">
            <div class="comment-head"><span>${esc(c.nickname)} · ${'★'.repeat(c.rating || 5)}</span><span>${esc((c.createTime || '').replace('T', ' '))}</span></div>
            <div>${esc(c.content)}</div>
          </div>`).join('') : '<div class="muted">还没有评价</div>'}
        ${currentUser
          ? `<div class="form-row" style="margin-top:14px">
               <textarea id="commentInput" rows="2" maxlength="500" placeholder="确认收货后可以评价该商品"></textarea>
               <div style="margin-top:8px;display:flex;gap:10px;align-items:center">
                 <select id="ratingSelect" style="width:90px">
                   <option value="5">★★★★★</option><option value="4">★★★★</option><option value="3">★★★</option>
                   <option value="2">★★</option><option value="1">★</option>
                 </select>
                 <button id="commentBtn">发表评价</button>
               </div>
             </div>`
          : `<p class="muted"><a href="#/login" style="color:var(--primary)">登录</a> 后可评价</p>`}
      </div>`;

    const addCart = document.getElementById('addCartBtn');
    if (addCart) addCart.onclick = async () => {
        if (!requireLogin()) return;
        try {
            await api('POST', '/api/cart', { productId: id, quantity: Number(document.getElementById('qtyInput').value) });
            toast('已加入购物车');
        } catch (e) { toast(e.message, 'error'); }
    };
    const buy = document.getElementById('buyBtn');
    if (buy) buy.onclick = async () => {
        if (!requireLogin()) return;
        try {
            const order = await api('POST', '/api/orders', { productId: id, quantity: Number(document.getElementById('qtyInput').value) });
            toast(`下单成功（订单号 ${order.orderNo}）`);
            location.hash = '#/orders';
        } catch (e) { toast(e.message, 'error'); }
    };
    const delist = document.getElementById('delistBtn');
    if (delist) delist.onclick = async () => {
        try { await api('PUT', `/api/products/${id}/status?status=2`); toast('已下架'); renderDetail(id); }
        catch (e) { toast(e.message, 'error'); }
    };
    const relist = document.getElementById('relistBtn');
    if (relist) relist.onclick = async () => {
        try { await api('PUT', `/api/products/${id}/status?status=0`); toast('已重新上架'); renderDetail(id); }
        catch (e) { toast(e.message, 'error'); }
    };
    const commentBtn = document.getElementById('commentBtn');
    if (commentBtn) commentBtn.onclick = async () => {
        const content = document.getElementById('commentInput').value.trim();
        if (!content) { toast('请填写评价内容', 'error'); return; }
        try {
            await api('POST', `/api/products/${id}/comments`, { content, rating: Number(document.getElementById('ratingSelect').value) });
            toast('评价成功');
            renderDetail(id);
        } catch (e) { toast(e.message, 'error'); }
    };
}

/* ---------- 发布 / 编辑商品 ---------- */
async function renderProductForm(id) {
    if (!requireLogin()) return;
    let product = null;
    if (id) {
        product = await api('GET', `/api/products/${id}`);
        if (product.userId !== currentUser.id) { toast('只能编辑自己发布的商品', 'error'); location.hash = '#/'; return; }
    }
    appEl.innerHTML = `
      <div class="panel" style="max-width:720px;margin:22px auto">
        <h2 style="margin-top:0">${id ? '编辑商品' : '发布商品'}</h2>
        <form id="productForm">
          <div class="form-row"><label>标题 *</label>
            <input id="fTitle" maxlength="200" value="${esc(product?.title || '')}" required></div>
          <div class="form-row"><label>描述</label>
            <textarea id="fDesc" rows="4" maxlength="2000">${esc(product?.description || '')}</textarea></div>
          <div class="form-grid">
            <div class="form-row"><label>分类</label>
              <select id="fCategory">
                <option value="">未分类</option>
                ${categories.map(c => `<option value="${c.id}" ${String(c.id) === String(product?.categoryId) ? 'selected' : ''}>${esc(c.name)}</option>`).join('')}
              </select></div>
            <div class="form-row"><label>库存 *</label>
              <input id="fStock" type="number" min="1" max="9999" value="${product?.stock ?? 1}" required></div>
          </div>
          <div class="form-grid">
            <div class="form-row"><label>价格（元）*</label>
              <input id="fPrice" type="number" step="0.01" min="0.01" value="${product?.price ?? ''}" required></div>
            <div class="form-row"><label>原价（元）</label>
              <input id="fOriginal" type="number" step="0.01" min="0.01" value="${product?.originalPrice ?? ''}"></div>
          </div>
          <div class="form-row"><label>图片链接（每行一个 URL，可选）</label>
            <textarea id="fImages" rows="3">${esc(parseImages(product?.images).join('\n'))}</textarea>
            <div class="hint">没有图床的话可以先留空</div></div>
          <div style="display:flex;gap:10px;justify-content:flex-end">
            <a class="btn outline" href="#/">取消</a>
            <button type="submit">${id ? '保存修改' : '发布商品'}</button>
          </div>
        </form>
      </div>`;

    document.getElementById('productForm').onsubmit = async (e) => {
        e.preventDefault();
        const payload = {
            title: document.getElementById('fTitle').value.trim(),
            description: document.getElementById('fDesc').value,
            categoryId: document.getElementById('fCategory').value ? Number(document.getElementById('fCategory').value) : null,
            price: Number(document.getElementById('fPrice').value),
            originalPrice: document.getElementById('fOriginal').value ? Number(document.getElementById('fOriginal').value) : null,
            stock: Number(document.getElementById('fStock').value),
            images: document.getElementById('fImages').value.split('\n').map(s => s.trim()).filter(Boolean)
        };
        try {
            const saved = id
                ? await api('PUT', `/api/products/${id}`, payload)
                : await api('POST', '/api/products', payload);
            toast(id ? '修改成功' : '发布成功');
            location.hash = '#/product/' + saved.id;
        } catch (err) { toast(err.message, 'error'); }
    };
}

/* ---------- 购物车 ---------- */
async function renderCart() {
    if (!requireLogin()) return;
    const items = await api('GET', '/api/cart');
    const total = items.reduce((sum, item) => sum + (item.status === 0 ? Number(item.price) * item.quantity : 0), 0);
    appEl.innerHTML = `
      <h2>我的购物车</h2>
      ${items.length ? `<div class="panel">${items.map(item => `
        <div class="cart-item" data-id="${item.id}">
          ${coverHtml(item.images, true)}
          <div class="grow">
            <a href="#/product/${item.productId}"><strong>${esc(item.title)}</strong></a>
            <div class="muted">${money(item.price)} ${item.status !== 0 ? '<span class="badge sold">已不在售</span>' : ''} · 库存 ${item.stock}</div>
          </div>
          <div class="qty-row">
            <input type="number" min="1" max="${item.stock}" value="${item.quantity}" data-role="qty">
            <button class="small outline" data-role="save">改数量</button>
            <button class="small danger" data-role="buy" ${item.status !== 0 ? 'disabled' : ''}>下单</button>
            <button class="small ghost" data-role="remove">删除</button>
          </div>
          <div style="width:80px;text-align:right" class="price">${money(Number(item.price) * item.quantity)}</div>
        </div>`).join('')}
        <div style="display:flex;justify-content:flex-end;margin-top:14px">
          <strong>合计：<span class="price">${money(total)}</span></strong>
        </div>
      </div>` : `<div class="empty">购物车是空的，去<a href="#/" style="color:var(--primary)">首页</a>逛逛吧</div>`}`;

    appEl.querySelectorAll('.cart-item').forEach(row => {
        const id = row.dataset.id;
        const qtyInput = row.querySelector('[data-role=qty]');
        row.querySelector('[data-role=save]').onclick = async () => {
            try {
                await api('PUT', `/api/cart/${id}`, { quantity: Number(qtyInput.value) });
                toast('数量已更新');
                renderCart();
            } catch (e) { toast(e.message, 'error'); }
        };
        row.querySelector('[data-role=buy]').onclick = async () => {
            try {
                const order = await api('POST', '/api/orders', { productId: Number(row.querySelector('a').getAttribute('href').split('/').pop()), quantity: Number(qtyInput.value) });
                toast('下单成功，去订单里支付');
                location.hash = '#/orders';
            } catch (e) { toast(e.message, 'error'); }
        };
        row.querySelector('[data-role=remove]').onclick = async () => {
            try { await api('DELETE', `/api/cart/${id}`); renderCart(); } catch (e) { toast(e.message, 'error'); }
        };
    });
}

/* ---------- 我的发布 ---------- */
async function renderMyProducts() {
    if (!requireLogin()) return;
    const list = await api('GET', '/api/products/mine');
    appEl.innerHTML = `
      <div style="display:flex;justify-content:space-between;align-items:center">
        <h2>我的发布（${list.length}）</h2>
        <a class="btn" href="#/publish">发布新商品</a>
      </div>
      ${list.length ? `<div class="grid">${list.map(p => `
        <div class="card">
          <a href="#/product/${p.id}">${coverHtml(p.images)}</a>
          <div class="card-body">
            <div class="card-title">${esc(p.title)}</div>
            <div class="price">${money(p.price)}</div>
            <div class="meta">
              <span class="badge ${p.status === 0 ? 'ok' : (p.status === 1 ? 'sold' : 'off')}">${p.status === 0 ? '在售' : (p.status === 1 ? '已售出' : '已下架')}</span>
              <span>库存 ${p.stock}</span><span>浏览 ${p.viewCount ?? 0}</span>
            </div>
            <div class="order-actions">
              <a class="btn outline small" href="#/edit/${p.id}">编辑</a>
              ${p.status === 0
                ? `<button class="small outline" data-act="off" data-id="${p.id}">下架</button>`
                : (p.status === 2 ? `<button class="small outline" data-act="on" data-id="${p.id}">上架</button>` : '')}
              <button class="small danger" data-act="delete" data-id="${p.id}">删除</button>
            </div>
          </div>
        </div>`).join('')}</div>` : `<div class="empty">还没有发布商品</div>`}`;

    appEl.querySelectorAll('[data-act]').forEach(btn => {
        btn.onclick = async () => {
            if (btn.dataset.act === 'delete') {
                if (!confirm('删除这条上架记录吗？删除后不再显示在“我的发布”，历史订单不受影响。')) return;
                try {
                    await api('DELETE', `/api/products/${btn.dataset.id}`);
                    toast('已删除上架记录');
                    renderMyProducts();
                } catch (e) { toast(e.message, 'error'); }
                return;
            }
            const status = btn.dataset.act === 'off' ? 2 : 0;
            try {
                await api('PUT', `/api/products/${btn.dataset.id}/status?status=${status}`);
                toast(status === 2 ? '已下架' : '已上架');
                renderMyProducts();
            } catch (e) { toast(e.message, 'error'); }
        };
    });
}

/* ---------- 订单 ---------- */
const ORDER_STATUS = { 0: '待付款', 1: '待发货', 2: '已发货', 3: '已确认收货', 4: '已取消' };

async function renderOrders() {
    if (!requireLogin()) return;
    const params = new URLSearchParams();
    params.set('role', orderState.role);
    if (orderState.status !== '') params.set('status', orderState.status);
    params.set('page', 1);
    params.set('size', 50);
    const data = await api('GET', '/api/orders?' + params.toString());
    const list = data.list || [];

    const statusTabs = [['', '全部'], ['0', '待付款'], ['1', '待发货'], ['2', '已发货'], ['3', '已完成'], ['4', '已取消']]
        .map(([val, label]) => `<button class="tab-btn ${String(orderState.status) === val ? 'active' : ''}" data-status="${val}">${label}</button>`).join('');

    appEl.innerHTML = `
      <h2>我的订单</h2>
      <div class="tabs">
        <button class="tab-btn ${orderState.role === 'buyer' ? 'active' : ''}" data-role="buyer">我买到的</button>
        <button class="tab-btn ${orderState.role === 'seller' ? 'active' : ''}" data-role="seller">我卖出的</button>
      </div>
      <div class="tabs">${statusTabs}</div>
      ${list.length ? `<div class="panel">${list.map(o => `
        <div class="order-card">
          <div class="order-head">
            <span>订单号：${esc(o.orderNo)}</span>
            <span>${esc((o.createTime || '').replace('T', ' '))}</span>
          </div>
          <a class="order-main order-link" href="#/product/${o.productId}">
            ${coverHtml(o.productImages, true)}
            <div class="grow">
              <strong>${esc(o.productTitle || '商品 #' + o.productId)}</strong>
              <div class="muted">${money(o.totalPrice)} × ${o.quantity} 件 · 买家 ${esc(o.buyerName || '')} · 卖家 ${esc(o.sellerName || '')}</div>
            </div>
            <span class="badge ${o.status === 3 ? 'ok' : ''}">${ORDER_STATUS[o.status] || o.status}</span>
          </a>
          <div class="order-actions">
            ${orderState.role === 'buyer' && o.status === 0 ? `<button class="small" data-action="pay" data-id="${o.id}">去支付</button>` : ''}
            ${orderState.role === 'buyer' && o.status === 0 ? `<button class="small outline" data-action="cancel" data-id="${o.id}">取消订单</button>` : ''}
            ${orderState.role === 'seller' && o.status === 0 ? `<button class="small outline" data-action="cancel" data-id="${o.id}">取消订单</button>` : ''}
            ${orderState.role === 'seller' && o.status === 1 ? `<button class="small" data-action="ship" data-id="${o.id}">发货</button>` : ''}
            ${orderState.role === 'buyer' && o.status === 2 ? `<button class="small" data-action="confirm" data-id="${o.id}">确认收货</button>` : ''}
            ${orderState.role === 'buyer' && o.status === 3 ? `<a class="btn small outline" href="#/product/${o.productId}">去评价</a>` : ''}
            ${(o.status === 3 || o.status === 4) ? `<button class="small ghost" data-action="delete" data-id="${o.id}">删除订单</button>` : ''}
          </div>
        </div>`).join('')}</div>` : `<div class="empty">暂无订单</div>`}`;

    appEl.querySelectorAll('[data-role]').forEach(btn => {
        btn.onclick = () => { orderState.role = btn.dataset.role; renderOrders(); };
    });
    appEl.querySelectorAll('[data-status]').forEach(btn => {
        btn.onclick = () => { orderState.status = btn.dataset.status; renderOrders(); };
    });
    appEl.querySelectorAll('[data-action]').forEach(btn => {
        btn.onclick = async () => {
            const action = btn.dataset.action;
            const id = btn.dataset.id;
            if (action === 'cancel' && !confirm('确定取消这个订单吗？')) return;
            if (action === 'delete') {
                if (!confirm('确定删除这条订单记录吗？删除后不可恢复。')) return;
                try {
                    await api('DELETE', `/api/orders/${id}`);
                    toast('订单已删除');
                    renderOrders();
                } catch (e) { toast(e.message, 'error'); }
                return;
            }
            try {
                await api('POST', `/api/orders/${id}/${action}`);
                toast('操作成功');
                renderOrders();
            } catch (e) { toast(e.message, 'error'); }
        };
    });
}

/* ---------- 登录 / 注册 ---------- */
function renderLogin() {
    appEl.innerHTML = `
      <div class="auth-grid">
        <div class="panel">
          <h2 style="margin-top:0">登录</h2>
          <form id="loginForm">
            <div class="form-row"><label>用户名</label><input id="loginName" required autocomplete="username"></div>
            <div class="form-row"><label>密码</label><input id="loginPass" type="password" required autocomplete="current-password"></div>
            <button type="submit" style="width:100%">登录</button>
          </form>
        </div>
        <div class="panel">
          <h2 style="margin-top:0">注册</h2>
          <form id="registerForm">
            <div class="form-row"><label>用户名（3-20 位字母/数字/下划线）</label><input id="regName" required></div>
            <div class="form-row"><label>密码（6-32 位）</label><input id="regPass" type="password" required></div>
            <div class="form-row"><label>昵称</label><input id="regNick"></div>
            <div class="form-row"><label>邮箱（可选）</label><input id="regEmail" type="email"></div>
            <button type="submit" style="width:100%">注册并登录</button>
          </form>
        </div>
      </div>`;

    document.getElementById('loginForm').onsubmit = async (e) => {
        e.preventDefault();
        try {
            currentUser = await api('POST', '/api/auth/login', {
                username: document.getElementById('loginName').value.trim(),
                password: document.getElementById('loginPass').value
            });
            renderHeader();
            toast('登录成功');
            location.hash = '#/';
        } catch (err) { toast(err.message, 'error'); }
    };
    document.getElementById('registerForm').onsubmit = async (e) => {
        e.preventDefault();
        try {
            await api('POST', '/api/auth/register', {
                username: document.getElementById('regName').value.trim(),
                password: document.getElementById('regPass').value,
                nickname: document.getElementById('regNick').value.trim(),
                email: document.getElementById('regEmail').value.trim()
            });
            currentUser = await api('POST', '/api/auth/login', {
                username: document.getElementById('regName').value.trim(),
                password: document.getElementById('regPass').value
            });
            renderHeader();
            toast('注册成功，已登录');
            location.hash = '#/';
        } catch (err) { toast(err.message, 'error'); }
    };
}

/* ---------- 路由 ---------- */
async function route() {
    const raw = (location.hash || '#/').replace(/^#\/?/, '');
    const [part1, part2] = raw.split('/');
    try {
        if (!part1) await renderHome();
        else if (part1 === 'product') await renderDetail(Number(part2));
        else if (part1 === 'publish') await renderProductForm(null);
        else if (part1 === 'edit') await renderProductForm(Number(part2));
        else if (part1 === 'cart') await renderCart();
        else if (part1 === 'myproducts') await renderMyProducts();
        else if (part1 === 'orders') await renderOrders();
        else if (part1 === 'login') renderLogin();
        else await renderHome();
    } catch (e) {
        if (e.status === 401) {
            currentUser = null;
            renderHeader();
        }
        appEl.innerHTML = `<div class="empty">出错了：${esc(e.message)}</div>`;
    }
}

// 启动：先读取登录态和分类列表，再启动路由
(async function start() {
    try { currentUser = await api('GET', '/api/auth/me'); } catch (e) { currentUser = null; }
    try { categories = await api('GET', '/api/categories'); } catch (e) { categories = []; }
    renderHeader();
    window.addEventListener('hashchange', route);
    route();
})();
