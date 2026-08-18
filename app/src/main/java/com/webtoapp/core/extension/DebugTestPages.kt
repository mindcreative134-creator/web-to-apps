package com.webtoapp.core.extension

import com.webtoapp.core.i18n.AppStringsProvider

/**
 *
 * multiple use extension.
 */
object DebugTestPages {
    
    /**
     * Get.
     */
    fun getAll(): List<TestPage> = listOf(
        basicHtmlPage(),
        formTestPage(),
        mediaTestPage(),
        adSimulatorPage(),
        popupTestPage(),
        scrollTestPage(),
        apiTestPage(),
        styleTestPage()
    )
    
    /**
     * HTML.
     */
    private fun basicHtmlPage() = TestPage(
        id = "basic-html",
        name = AppStringsProvider.current().testPageBasicHtml,
        description = AppStringsProvider.current().testPageBasicHtmlDesc,
        icon = "📄",
        html = """
<!DOCTYPE html>
<html lang="zh">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>HTML</title>
    <style>
        body { font-family: system-ui, sans-serif; padding: 20px; max-width: 800px; margin: 0 auto; }
        h1 { color: #333; }
        .card { background: #f5f5f5; padding: 15px; border-radius: 8px; margin: 10px 0; }
        .highlight { background: #fff3cd; padding: 10px; border-left: 4px solid #ffc107; }
        button { padding: 10px 20px; background: #007bff; color: white; border: none; border-radius: 5px; cursor: pointer; }
        button:hover { background: #0056b3; }
        a { color: #007bff; }
        img { max-width: 100%; border-radius: 8px; }
    </style>
</head>
<body>
    <h1>🧪 HTML</h1>
    <p>Extension Modules。</p>
    
    <div class="card">
        <h2></h2>
        <p>。<strong></strong>，<em></em>。</p>
        <p class="highlight">Notice。</p>
    </div>
    
    <div class="card">
        <h2>Link</h2>
        <ul>
            <li><a href="https://example.com">Link1</a></li>
            <li><a href="https://test.com">Link2</a></li>
            <li><a href="#section"></a></li>
        </ul>
    </div>
    
    <div class="card">
        <h2></h2>
        <button onclick="alert('!')"></button>
        <button class="close-btn" onclick="this.parentElement.style.display='none'">Close</button>
    </div>
    
    <div class="card">
        <h2></h2>
        <img src="https://via.placeholder.com/400x200" alt="">
    </div>
    
    <div class="card" id="section">
        <h2></h2>
        <table border="1" style="width:100%;border-collapse:collapse;">
            <tr><th></th><th></th><th></th></tr>
            <tr><td>A</td><td>100</td><td></td></tr>
            <tr><td>B</td><td>200</td><td>Warning</td></tr>
            <tr><td>C</td><td>300</td><td>Error</td></tr>
        </table>
    </div>
</body>
</html>
        """.trimIndent()
    )

    /**
     * single.
     */
    private fun formTestPage() = TestPage(
        id = "form-test",
        name = AppStringsProvider.current().testPageForm,
        description = AppStringsProvider.current().testPageFormDesc,
        icon = "📝",
        html = """
<!DOCTYPE html>
<html lang="zh">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title></title>
    <style>
        body { font-family: system-ui, sans-serif; padding: 20px; max-width: 600px; margin: 0 auto; }
        .form-group { margin: 15px 0; }
        label { display: block; margin-bottom: 5px; font-weight: bold; }
        input, select, textarea { width: 100%; padding: 10px; border: 1px solid #ddd; border-radius: 5px; box-sizing: border-box; }
        button { padding: 12px 24px; background: #28a745; color: white; border: none; border-radius: 5px; cursor: pointer; }
    </style>
</head>
<body>
    <h1>📝 </h1>
    <form id="testForm">
        <div class="form-group">
            <label for="username">Username</label>
            <input type="text" id="username" name="username" placeholder="Username">
        </div>
        <div class="form-group">
            <label for="email">Email</label>
            <input type="email" id="email" name="email" placeholder="Email">
        </div>
        <div class="form-group">
            <label for="password">Password</label>
            <input type="password" id="password" name="password" placeholder="Password">
        </div>
        <div class="form-group">
            <label for="phone"></label>
            <input type="tel" id="phone" name="phone" placeholder="">
        </div>
        <div class="form-group">
            <label for="gender"></label>
            <select id="gender" name="gender">
                <option value=""></option>
                <option value="male"></option>
                <option value="female"></option>
            </select>
        </div>
        <div class="form-group">
            <label for="bio"></label>
            <textarea id="bio" name="bio" rows="4" placeholder=""></textarea>
        </div>
        <div class="form-group">
            <label><input type="checkbox" name="agree"> </label>
        </div>
        <button type="submit"></button>
    </form>
    <script>
        document.getElementById('testForm').onsubmit = function(e) {
            e.preventDefault();
            const data = new FormData(this);
            console.log(':', Object.fromEntries(data));
            alert('！。');
        };
    </script>
</body>
</html>
        """.trimIndent()
    )
    
    /**
     */
    private fun mediaTestPage() = TestPage(
        id = "media-test",
        name = AppStringsProvider.current().testPageMedia,
        description = AppStringsProvider.current().testPageMediaDesc,
        icon = "🎬",
        html = """
<!DOCTYPE html>
<html lang="zh">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title></title>
    <style>
        body { font-family: system-ui, sans-serif; padding: 20px; max-width: 800px; margin: 0 auto; }
        .media-section { margin: 20px 0; padding: 15px; background: #f5f5f5; border-radius: 8px; }
        img { max-width: 100%; border-radius: 8px; cursor: pointer; }
        video, audio { width: 100%; }
        .gallery { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; }
    </style>
</head>
<body>
    <h1>🎬 </h1>
    
    <div class="media-section">
        <h2></h2>
        <div class="gallery">
            <img src="https://via.placeholder.com/300x200/FF6B6B/fff?text=Image+1" alt="1">
            <img src="https://via.placeholder.com/300x200/4ECDC4/fff?text=Image+2" alt="2">
            <img src="https://via.placeholder.com/300x200/45B7D1/fff?text=Image+3" alt="3">
            <img src="https://via.placeholder.com/300x200/96CEB4/fff?text=Image+4" alt="4">
            <img src="https://via.placeholder.com/300x200/FFEAA7/333?text=Image+5" alt="5">
            <img src="https://via.placeholder.com/300x200/DDA0DD/fff?text=Image+6" alt="6">
        </div>
    </div>
    
    <div class="media-section">
        <h2></h2>
        <video controls poster="https://via.placeholder.com/800x450/333/fff?text=Video+Poster">
            <source src="https://www.w3schools.com/html/mov_bbb.mp4" type="video/mp4">
            。
        </video>
    </div>
    
    <div class="media-section">
        <h2></h2>
        <audio controls>
            <source src="https://www.w3schools.com/html/horse.mp3" type="audio/mpeg">
            。
        </audio>
    </div>
</body>
</html>
        """.trimIndent()
    )

    /**
     */
    private fun adSimulatorPage() = TestPage(
        id = "ad-simulator",
        name = AppStringsProvider.current().testPageAdSimulator,
        description = AppStringsProvider.current().testPageAdSimulatorDesc,
        icon = "🛡️",
        html = """
<!DOCTYPE html>
<html lang="zh">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Ad</title>
    <style>
        body { font-family: system-ui, sans-serif; padding: 20px; }
        .content { max-width: 800px; margin: 0 auto; }
        .ad-banner, .ads-container, .advertisement, [data-ad] {
            background: linear-gradient(45deg, #ff6b6b, #feca57);
            color: white; padding: 20px; margin: 15px 0; border-radius: 8px; text-align: center;
        }
        .sponsored { background: #dfe6e9; padding: 15px; margin: 10px 0; border-radius: 5px; }
        #popup-ad { position: fixed; top: 50%; left: 50%; transform: translate(-50%, -50%);
            background: white; padding: 30px; border-radius: 10px; box-shadow: 0 10px 40px rgba(0,0,0,0.3);
            z-index: 1000; text-align: center; }
        .overlay { position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(0,0,0,0.5); z-index: 999; }
        .close-btn { position: absolute; top: 10px; right: 10px; cursor: pointer; font-size: 20px; }
    </style>
</head>
<body>
    <div class="content">
        <h1>🛡️ Ad</h1>
        <p>Ad，Ad。</p>
        
        <div class="ad-banner">
            <h3>📢 Ad (class="ad-banner")</h3>
            <p>Ad</p>
        </div>
        
        <p>，。</p>
        
        <div class="ads-container">
            <h3>📢 Ad (class="ads-container")</h3>
            <p>Ad</p>
        </div>
        
        <p>...</p>
        
        <div class="advertisement">
            <h3>📢 Ad (class="advertisement")</h3>
            <p>Advertisement Area</p>
        </div>
        
        <div data-ad="true">
            <h3>📢 Ad (data-ad="true")</h3>
            <p>Data Ad Element</p>
        </div>
        
        <div class="sponsored">
            <h4> (class="sponsored")</h4>
            <p></p>
        </div>
    </div>
    
    <div class="overlay" id="overlay"></div>
    <div id="popup-ad">
        <span class="close-btn" onclick="document.getElementById('popup-ad').style.display='none';document.getElementById('overlay').style.display='none';">✕</span>
        <h2>🎁 Ad</h2>
        <p>！！</p>
        <button onclick="document.getElementById('popup-ad').style.display='none';document.getElementById('overlay').style.display='none';">Close</button>
    </div>
</body>
</html>
        """.trimIndent()
    )
    
    /**
     */
    private fun popupTestPage() = TestPage(
        id = "popup-test",
        name = AppStringsProvider.current().testPagePopup,
        description = AppStringsProvider.current().testPagePopupDesc,
        icon = "💬",
        html = """
<!DOCTYPE html>
<html lang="zh">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title></title>
    <style>
        body { font-family: system-ui, sans-serif; padding: 20px; max-width: 600px; margin: 0 auto; }
        button { padding: 12px 24px; margin: 5px; background: #007bff; color: white; border: none; border-radius: 5px; cursor: pointer; }
        .modal { display: none; position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(0,0,0,0.5); z-index: 1000; }
        .modal-content { position: absolute; top: 50%; left: 50%; transform: translate(-50%, -50%);
            background: white; padding: 30px; border-radius: 10px; min-width: 300px; }
        .modal-close { position: absolute; top: 10px; right: 15px; font-size: 24px; cursor: pointer; }
        .cookie-banner { position: fixed; bottom: 0; left: 0; right: 0; background: #333; color: white; padding: 20px; z-index: 999; }
        .notification-prompt { position: fixed; top: 20px; right: 20px; background: white; padding: 20px; border-radius: 10px; box-shadow: 0 4px 20px rgba(0,0,0,0.2); z-index: 1000; }
    </style>
</head>
<body>
    <h1>💬 </h1>
    <p>：</p>
    
    <button onclick="document.getElementById('modal1').style.display='block'"></button>
    <button onclick="alert(' Alert ')">Alert </button>
    <button onclick="confirm(' Confirm ')">Confirm </button>
    <button onclick="prompt(' Prompt ')">Prompt </button>
    <button onclick="window.open('about:blank', '_blank', 'width=400,height=300')"></button>
    <button onclick="Notification.requestPermission()"></button>
    
    <div id="modal1" class="modal">
        <div class="modal-content">
            <span class="modal-close" onclick="this.parentElement.parentElement.style.display='none'">×</span>
            <h2></h2>
            <p>。</p>
            <button onclick="this.parentElement.parentElement.style.display='none'">Close</button>
        </div>
    </div>
    
    <div class="cookie-banner" id="cookieBanner">
        🍪 Website Cookie 。
        <button onclick="this.parentElement.style.display='none'" style="margin-left:20px;"></button>
        <button onclick="this.parentElement.style.display='none'"></button>
    </div>
    
    <div class="notification-prompt" id="notifPrompt">
        🔔 Send？
        <div style="margin-top:10px;">
            <button onclick="this.parentElement.parentElement.style.display='none'"></button>
            <button onclick="this.parentElement.parentElement.style.display='none'"></button>
        </div>
    </div>
</body>
</html>
        """.trimIndent()
    )

    /**
     */
    private fun scrollTestPage() = TestPage(
        id = "scroll-test",
        name = AppStringsProvider.current().testPageScroll,
        description = AppStringsProvider.current().testPageScrollDesc,
        icon = "📜",
        html = """
<!DOCTYPE html>
<html lang="zh">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title></title>
    <style>
        body { font-family: system-ui, sans-serif; padding: 20px; max-width: 800px; margin: 0 auto; }
        .section { min-height: 500px; padding: 30px; margin: 20px 0; border-radius: 10px; }
        .section:nth-child(odd) { background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); color: white; }
        .section:nth-child(even) { background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%); color: white; }
        h2 { font-size: 2em; }
        .scroll-indicator { position: fixed; top: 10px; right: 10px; background: rgba(0,0,0,0.7); color: white; padding: 10px; border-radius: 5px; }
    </style>
</head>
<body>
    <div class="scroll-indicator" id="scrollIndicator">: 0%</div>
    
    <h1>📜 </h1>
    <p>，Extension Modules。</p>
    
    <div class="section"><h2> 1 </h2><p>...</p></div>
    <div class="section"><h2> 2 </h2><p>...</p></div>
    <div class="section"><h2> 3 </h2><p>...</p></div>
    <div class="section"><h2> 4 </h2><p>...</p></div>
    <div class="section"><h2> 5 </h2><p>！</p></div>
    
    <script>
        window.addEventListener('scroll', () => {
            const scrollTop = window.scrollY;
            const docHeight = document.documentElement.scrollHeight - window.innerHeight;
            const scrollPercent = Math.round((scrollTop / docHeight) * 100);
            document.getElementById('scrollIndicator').textContent = ': ' + scrollPercent + '%';
        });
    </script>
</body>
</html>
        """.trimIndent()
    )
    
    /**
     * API.
     */
    private fun apiTestPage() = TestPage(
        id = "api-test",
        name = AppStringsProvider.current().testPageApi,
        description = AppStringsProvider.current().testPageApiDesc,
        icon = "🌐",
        html = """
<!DOCTYPE html>
<html lang="zh">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>API</title>
    <style>
        body { font-family: system-ui, sans-serif; padding: 20px; max-width: 800px; margin: 0 auto; }
        button { padding: 10px 20px; margin: 5px; background: #007bff; color: white; border: none; border-radius: 5px; cursor: pointer; }
        .result { background: #f5f5f5; padding: 15px; border-radius: 8px; margin: 10px 0; font-family: monospace; white-space: pre-wrap; max-height: 300px; overflow-y: auto; }
        .loading { color: #666; }
        .error { color: #dc3545; }
        .success { color: #28a745; }
    </style>
</head>
<body>
    <h1>🌐 API</h1>
    <p>：</p>
    
    <div>
        <button onclick="testFetch()">Fetch </button>
        <button onclick="testXHR()">XHR </button>
        <button onclick="testBeacon()">Beacon </button>
        <button onclick="testWebSocket()">WebSocket</button>
        <button onclick="clearResult()"></button>
    </div>
    
    <div id="result" class="result">...</div>
    
    <script>
        const resultEl = document.getElementById('result');
        
        function log(msg, type = '') {
            const time = new Date().toLocaleTimeString();
            resultEl.innerHTML += '<div class="' + type + '">[' + time + '] ' + msg + '</div>';
            resultEl.scrollTop = resultEl.scrollHeight;
        }
        
        function clearResult() { resultEl.innerHTML = ''; }
        
        async function testFetch() {
            log(' Fetch ...', 'loading');
            try {
                const res = await fetch('https://jsonplaceholder.typicode.com/posts/1');
                const data = await res.json();
                log('Fetch Success: ' + JSON.stringify(data, null, 2), 'success');
            } catch(e) {
                log('Fetch Failed: ' + e.message, 'error');
            }
        }
        
        function testXHR() {
            log(' XHR ...', 'loading');
            const xhr = new XMLHttpRequest();
            xhr.open('GET', 'https://jsonplaceholder.typicode.com/users/1');
            xhr.onload = () => log('XHR Success: ' + xhr.responseText.substring(0, 200) + '...', 'success');
            xhr.onerror = () => log('XHR Failed', 'error');
            xhr.send();
        }
        
        function testBeacon() {
            const success = navigator.sendBeacon('/beacon-test', 'test data');
            log('Beacon Send: ' + (success ? 'Success' : 'Failed'), success ? 'success' : 'error');
        }
        
        function testWebSocket() {
            log(' WebSocket ...', 'loading');
            try {
                const ws = new WebSocket('wss://echo.websocket.org');
                ws.onopen = () => { log('WebSocket ', 'success'); ws.send('Hello'); };
                ws.onmessage = (e) => log('WebSocket : ' + e.data, 'success');
                ws.onerror = () => log('WebSocket Error', 'error');
                ws.onclose = () => log('WebSocket Close');
            } catch(e) {
                log('WebSocket Failed: ' + e.message, 'error');
            }
        }
    </script>
</body>
</html>
        """.trimIndent()
    )
    
    /**
     */
    private fun styleTestPage() = TestPage(
        id = "style-test",
        name = AppStringsProvider.current().testPageStyle,
        description = AppStringsProvider.current().testPageStyleDesc,
        icon = "🎨",
        html = """
<!DOCTYPE html>
<html lang="zh">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title></title>
    <style>
        body { font-family: system-ui, sans-serif; padding: 20px; max-width: 800px; margin: 0 auto; background: #fff; color: #333; }
        .color-box { width: 100px; height: 100px; display: inline-block; margin: 10px; border-radius: 10px; }
        .typography { margin: 20px 0; padding: 20px; background: #f5f5f5; border-radius: 10px; }
        .layout-demo { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; margin: 20px 0; }
        .layout-item { background: #e0e0e0; padding: 20px; text-align: center; border-radius: 5px; }
        .animation-demo { padding: 20px; background: linear-gradient(45deg, #667eea, #764ba2); color: white; border-radius: 10px; }
    </style>
</head>
<body>
    <h1>🎨 </h1>
    
    <h2></h2>
    <div class="color-box" style="background:#FF6B6B"></div>
    <div class="color-box" style="background:#4ECDC4"></div>
    <div class="color-box" style="background:#45B7D1"></div>
    <div class="color-box" style="background:#96CEB4"></div>
    <div class="color-box" style="background:#FFEAA7"></div>
    
    <h2></h2>
    <div class="typography">
        <h1> H1</h1>
        <h2> H2</h2>
        <h3> H3</h3>
        <p>。<strong></strong>，<em></em>，<u></u>。</p>
        <p style="font-size:12px"> (12px)</p>
        <p style="font-size:16px"> (16px)</p>
        <p style="font-size:20px"> (20px)</p>
    </div>
    
    <h2></h2>
    <div class="layout-demo">
        <div class="layout-item"> 1</div>
        <div class="layout-item"> 2</div>
        <div class="layout-item"> 3</div>
        <div class="layout-item"> 4</div>
        <div class="layout-item"> 5</div>
        <div class="layout-item"> 6</div>
    </div>
    
    <h2></h2>
    <div class="animation-demo">
        <p>。</p>
    </div>
</body>
</html>
        """.trimIndent()
    )
}

/**
 */
data class TestPage(
    val id: String,
    val name: String,
    val description: String,
    val icon: String,
    val html: String
) {
    /**
     * data URL.
     */
    fun toDataUrl(): String {
        val encoded = android.util.Base64.encodeToString(
            html.toByteArray(Charsets.UTF_8),
            android.util.Base64.NO_WRAP
        )
        return "data:text/html;base64,$encoded"
    }
}

