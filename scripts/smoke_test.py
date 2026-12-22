#!/usr/bin/env python3
"""接口冒烟测试：需要先启动 Spring Boot 应用（localhost:8080）"""
import http.cookiejar
import json
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

BASE = 'http://localhost:8080'


class Client:
    def __init__(self):
        self.cj = http.cookiejar.CookieJar()
        self.opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.cj))

    def call(self, method, path, body=None):
        data = None
        headers = {}
        if body is not None:
            data = json.dumps(body).encode('utf-8')
            headers['Content-Type'] = 'application/json; charset=utf-8'
        req = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
        try:
            with self.opener.open(req, timeout=15) as r:
                raw = r.read().decode('utf-8')
                try:
                    return r.status, json.loads(raw) if raw else None
                except json.JSONDecodeError:
                    return r.status, raw
        except urllib.error.HTTPError as e:
            raw = e.read().decode('utf-8')
            try:
                return e.code, json.loads(raw)
            except Exception:
                return e.code, raw


passed = 0
failed = 0


def check(name, cond, extra=''):
    global passed, failed
    if cond:
        passed += 1
        print('PASS', name)
    else:
        failed += 1
        print('FAIL', name, extra)


def ok(status, body):
    return status == 200 and isinstance(body, dict) and body.get('code') == 0


suffix = str(int(time.time()))[-5:]
seller_name = 'seller_' + suffix
buyer_name = 'buyer_' + suffix

anon = Client()

s, b = anon.call('GET', '/api/categories')
check('GET categories 200/code0', ok(s, b))
check('6 categories seeded', ok(s, b) and len(b['data']) == 6, str(b)[:200])

s, b = anon.call('GET', '/api/cart')
check('unauthenticated cart -> 401', s == 401 and b['code'] == 401, f'{s} {b}')

# ---------- 卖家：注册 / 登录 / 发布商品 ----------
seller = Client()
s, b = seller.call('POST', '/api/auth/register', {
    'username': seller_name, 'password': 'pass123456', 'nickname': '测试卖家'})
check('register seller', ok(s, b) and b['data']['username'] == seller_name, f'{s} {b}')

s, b = seller.call('POST', '/api/auth/login', {'username': seller_name, 'password': 'pass123456'})
check('login seller', ok(s, b), f'{s} {b}')

s, b = seller.call('POST', '/api/auth/login', {'username': seller_name, 'password': 'wrongpassword'})
check('wrong password -> 401', s == 401, f'{s} {b}')

s, b = seller.call('GET', '/api/auth/me')
check('me seller', ok(s, b) and b['data']['username'] == seller_name and 'password' not in b['data'], f'{s} {b}')

s, b = seller.call('POST', '/api/products', {
    'title': '二手机械键盘 ' + suffix,
    'description': '九成新，青轴，可小刀',
    'categoryId': 2,
    'price': 99.50,
    'originalPrice': 199.00,
    'images': ['https://example.com/kb.jpg'],
    'stock': 2,
})
check('create product', ok(s, b), f'{s} {b}')
product_id = b['data']['id'] if ok(s, b) else None

s, b = seller.call('POST', '/api/products', {'title': '', 'price': -1, 'stock': 0})
check('invalid product -> 400', s == 400 and b['code'] == 400, f'{s} {b}')

# ---------- 搜索 / 筛选 ----------
s, b = anon.call('GET', '/api/products?keyword=' + urllib.parse.quote('键盘') + '&sort=price_asc')
check('search keyword', ok(s, b) and any(p['id'] == product_id for p in b['data']['list']), f'{s} {str(b)[:200]}')

s, b = anon.call('GET', '/api/products?categoryId=2&page=1&size=5')
check('filter by category + pagination', ok(s, b) and 'list' in b['data'] and 'total' in b['data'], f'{s} {b}')

s, b = anon.call('GET', f'/api/products/{product_id}')
check('product detail + view count', ok(s, b) and b['data']['id'] == product_id, f'{s} {b}')
check('detail joined seller/category names', ok(s, b) and b['data'].get('sellerName') == '测试卖家' and b['data'].get('categoryName') == '电子产品', str(b)[:300])

s, b = seller.call('POST', '/api/products', {
    'title': '顺带测试的商品', 'description': 'x', 'categoryId': 1, 'price': 1, 'stock': 1})
check('create second product', ok(s, b), f'{s} {b}')
second_id = b['data']['id'] if ok(s, b) else None

# ---------- 买家：注册 / 登录 / 购物车 ----------
buyer = Client()
s, b = buyer.call('POST', '/api/auth/register', {
    'username': buyer_name, 'password': 'pass123456', 'nickname': '测试买家'})
check('register buyer', ok(s, b), f'{s} {b}')
s, b = buyer.call('POST', '/api/auth/login', {'username': buyer_name, 'password': 'pass123456'})
check('login buyer', ok(s, b), f'{s} {b}')

s, b = buyer.call('POST', '/api/cart', {'productId': product_id, 'quantity': 1})
check('cart add', ok(s, b), f'{s} {b}')
s, b = buyer.call('POST', '/api/cart', {'productId': product_id, 'quantity': 1})
check('cart add same product merges', ok(s, b), f'{s} {b}')
s, b = buyer.call('GET', '/api/cart')
cart_id = b['data'][0]['id'] if ok(s, b) and b['data'] else None
check('cart list merged quantity=2', ok(s, b) and b['data'] and b['data'][0]['quantity'] == 2 and b['data'][0]['productId'] == product_id, f'{s} {str(b)[:300]}')

s, b = buyer.call('PUT', f'/api/cart/{cart_id}', {'quantity': 3})
check('cart quantity over stock -> 400', s == 400, f'{s} {b}')

s, b = buyer.call('PUT', f'/api/cart/{cart_id}', {'quantity': 1})
check('cart update quantity', ok(s, b), f'{s} {b}')

# ---------- 下单 / 支付 / 发货 / 确认 ----------
s, b = seller.call('POST', '/api/orders', {'productId': product_id, 'quantity': 1})
check('buyer cannot buy own product -> 400', s == 400, f'{s} {b}')

s, b = buyer.call('POST', '/api/orders', {'productId': product_id, 'quantity': 1})
check('create order', ok(s, b), f'{s} {b}')
order_id = b['data']['id'] if ok(s, b) else None
check('order status 0, totalPrice 99.50', ok(s, b) and b['data']['status'] == 0 and float(b['data']['totalPrice']) == 99.5, str(b)[:300])

s, b = anon.call('GET', f'/api/products/{product_id}')
check('stock decreased to 1', ok(s, b) and b['data']['stock'] == 1, f'{s} {str(b)[:200]}')

s, b = buyer.call('GET', '/api/cart')
check('cart cleared after order', ok(s, b) and len(b['data']) == 0, f'{s} {b}')

s, b = seller.call('GET', '/api/orders?role=seller')
check('seller sees order', ok(s, b) and any(o['id'] == order_id for o in b['data']['list']), f'{s} {str(b)[:300]}')

s, b = seller.call('POST', f'/api/orders/{order_id}/pay')
check('seller cannot pay -> 403', s == 403, f'{s} {b}')

s, b = buyer.call('POST', f'/api/orders/{order_id}/pay')
check('buyer pay', ok(s, b) and b['data']['status'] == 1, f'{s} {b}')

s, b = buyer.call('POST', f'/api/comments') # bad path check not important
s, b = buyer.call('POST', f'/api/products/{product_id}/comments', {'content': '还没确认收货就评价', 'rating': 5})
check('comment before confirm -> 400', s == 400, f'{s} {b}')

s, b = buyer.call('POST', f'/api/orders/{order_id}/ship')
check('buyer cannot ship -> 403', s == 403, f'{s} {b}')

s, b = seller.call('POST', f'/api/orders/{order_id}/ship')
check('seller ship', ok(s, b) and b['data']['status'] == 2, f'{s} {b}')

s, b = seller.call('POST', f'/api/orders/{order_id}/confirm')
check('seller cannot confirm -> 403', s == 403, f'{s} {b}')

s, b = buyer.call('POST', f'/api/orders/{order_id}/confirm')
check('buyer confirm', ok(s, b) and b['data']['status'] == 3, f'{s} {b}')

s, b = buyer.call('POST', f'/api/products/{product_id}/comments', {'content': '东西不错，发货很快', 'rating': 5})
check('comment after confirm', ok(s, b), f'{s} {b}')

s, b = anon.call('GET', f'/api/products/{product_id}/comments')
check('comment list', ok(s, b) and len(b['data']) == 1 and b['data'][0]['nickname'] == '测试买家', f'{s} {b}')

# ---------- 取消订单恢复库存 ----------
s, b = buyer.call('POST', '/api/orders', {'productId': product_id, 'quantity': 1})
check('create order 2 (stock 1->0)', ok(s, b), f'{s} {b}')
order2_id = b['data']['id'] if ok(s, b) else None

s, b = buyer.call('GET', f'/api/orders/{order2_id}')
check('order detail', ok(s, b) and b['data']['id'] == order2_id, f'{s} {b}')

s, b = seller.call('GET', f'/api/orders/{order2_id}')
check('seller can view detail', ok(s, b), f'{s} {b}')

s, b = buyer.call('POST', f'/api/orders/{order2_id}/cancel')
check('cancel unpaid order', ok(s, b) and b['data']['status'] == 4, f'{s} {b}')

s, b = anon.call('GET', f'/api/products/{product_id}')
check('stock restored to 1, on sale again', ok(s, b) and b['data']['stock'] == 1 and b['data']['status'] == 0, f'{s} {str(b)[:200]}')

s, b = buyer.call('POST', f'/api/orders/{order2_id}/pay')
check('pay cancelled order -> 400', s == 400, f'{s} {b}')

s, b = buyer.call('POST', f'/api/orders/{order_id}/confirm')
check('confirm twice -> 400', s == 400, f'{s} {b}')

# ---------- 权限 / 校验 ----------
s, b = buyer.call('PUT', f'/api/products/{product_id}', {
    'title': '篡改标题', 'description': 'x', 'categoryId': 1, 'price': 1, 'stock': 1})
check('non-owner cannot update product -> 403', s == 403, f'{s} {b}')

s, b = anon.call('DELETE', f'/api/products/{product_id}')
check('anonymous delete -> 401', s == 401, f'{s} {b}')

s, b = seller.call('PUT', f'/api/products/{second_id}/status?status=2')
check('owner can delist product', ok(s, b), f'{s} {b}')

s, b = buyer.call('POST', '/api/orders', {'productId': second_id, 'quantity': 1})
check('cannot order delisted product -> 400', s == 400, f'{s} {b}')

s, b = buyer.call('GET', '/api/orders?role=buyer&status=3')
check('order list filter status=3', ok(s, b) and any(o['id'] == order_id for o in b['data']['list']), f'{s} {str(b)[:200]}')

# ---------- 删除订单 ----------
s, b = buyer.call('DELETE', f'/api/orders/{order2_id}')
check('delete cancelled order', s == 200 and b.get('code') == 0, f'{s} {b}')
s, b = buyer.call('GET', f'/api/orders/{order2_id}')
check('deleted order -> 404', s == 404, f'{s} {b}')

s, b = buyer.call('DELETE', f'/api/orders/{order_id}')
check('buyer delete completed order', s == 200, f'{s} {b}')
s, b = seller.call('GET', f'/api/orders/{order_id}')
check('deleted order gone for seller too', s == 404, f'{s} {b}')

s, b = buyer.call('POST', '/api/orders', {'productId': product_id, 'quantity': 1})
new_order_id = b['data']['id'] if ok(s, b) else None
s, b = buyer.call('DELETE', f'/api/orders/{new_order_id}')
check('cannot delete pending order -> 400', s == 400, f'{s} {b}')
s, b = anon.call('DELETE', f'/api/orders/{new_order_id}')
check('anonymous delete order -> 401', s == 401, f'{s} {b}')
s, b = buyer.call('POST', f'/api/orders/{new_order_id}/cancel')
check('cleanup pending order cancel', ok(s, b), f'{s} {b}')

# ---------- 删除上架记录（逻辑删除，保留历史订单） ----------
s, b = buyer.call('DELETE', f'/api/products/{product_id}')
check('non-owner cannot delete product -> 403', s == 403, f'{s} {b}')
s, b = seller.call('DELETE', f'/api/products/{second_id}')
check('delete listing record', ok(s, b), f'{s} {b}')
s, b = seller.call('GET', '/api/products/mine')
check('deleted listing hidden from mine', ok(s, b) and all(p['id'] != second_id for p in b['data']), f'{s} {str(b)[:200]}')
s, b = anon.call('GET', f'/api/products/{second_id}')
check('deleted product detail status 3', ok(s, b) and b['data']['status'] == 3, f'{s} {str(b)[:200]}')
s, b = anon.call('GET', '/api/products?keyword=' + urllib.parse.quote('顺带测试的商品'))
check('deleted product hidden from search', ok(s, b) and all(p['id'] != second_id for p in b['data']['list']), f'{s} {str(b)[:200]}')

s, b = anon.call('GET', '/swagger-ui/index.html')
check('swagger ui reachable', s == 200, f'{s}')

print(f'\n==== {passed} passed, {failed} failed ====')
sys.exit(1 if failed else 0)
