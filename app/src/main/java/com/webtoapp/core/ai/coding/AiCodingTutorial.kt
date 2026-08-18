package com.webtoapp.core.ai.coding

/**
 * HTMLAI - 
 * AIHTML
 */
object AiCodingTutorial {

    /**
     * 
     */
    data class TutorialChapter(
        val id: String,
        val title: String,
        val icon: String,           // Material Icon 
        val sections: List<TutorialSection>
    )

    /**
     * 
     */
    data class TutorialSection(
        val title: String,
        val content: String,
        val codeExample: String? = null,
        val tips: List<String> = emptyList()
    )

    /**
     * 
     */
    val chapters = listOf(
        // ===== ： =====
        TutorialChapter(
            id = "basics",
            title = "",
            icon = "School",
            sections = listOf(
                TutorialSection(
                    title = "HTML？",
                    content = """
HTML（HyperText Markup Language）BuildWeb。Web。

**：**
- ****： `<div>`、`<p>`、`<h1>` ，
- ****： `class`、`id`、`style`，
- ****：，

**HTML5：**
- ：`<header>`、`<nav>`、`<main>`、`<footer>`
- ：`<video>`、`<audio>`
- ：、
                    """.trimIndent(),
                    codeExample = """
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>My ProfileWeb</title>
</head>
<body>
    <header></header>
    <main></main>
    <footer></footer>
</body>
</html>
                    """.trimIndent(),
                    tips = listOf(
                        "AI，",
                        "HTML5Close<br>、<img>"
                    )
                ),
                TutorialSection(
                    title = "CSS？",
                    content = """
CSS（Cascading Style Sheets）Web，、、、。

**：**
- ****：
- ****： `color`、`margin`、`display`
- ****：content → padding → border → margin

**CSS：**
- **Flexbox**：
- **Grid**：
- **CSS**：`--primary-color: #3B82F6;`
- ****：`transition`、`animation`、`@keyframes`
                    """.trimIndent(),
                    codeExample = """
/* CSS */
:root {
    --primary: #3B82F6;
    --radius: 8px;
}

/* Flexbox */
.container {
    display: flex;
    justify-content: center;
    align-items: center;
    min-height: 100vh;
}

/*  */
.card {
    background: white;
    border-radius: var(--radius);
    padding: 20px;
    box-shadow: 0 4px 6px rgba(0,0,0,0.1);
}
                    """.trimIndent(),
                    tips = listOf(
                        "AICSS，",
                        "FlexboxGrid，float"
                    )
                ),
                TutorialSection(
                    title = "SVG？",
                    content = """
SVG（Scalable Vector Graphics），None。

**SVG：**
- **None**：PNG/JPG，
- ****：
- ****：CSSJavaScript
- ****：HTML

**：**
- Icon（Icons）
- Logo
- 
- 
- 

**AISVG：**
AI "SVGIcon"  "SVG..."
                    """.trimIndent(),
                    codeExample = """
<!-- SVGIcon -->
<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
    <circle cx="12" cy="12" r="10"/>
    <path d="M12 6v6l4 2"/>
</svg>

<!-- SVGCSS -->
<style>
    .icon { 
        color: #3B82F6; 
        transition: transform 0.2s;
    }
    .icon:hover { 
        transform: scale(1.1); 
    }
</style>
                    """.trimIndent(),
                    tips = listOf(
                        "AI：'IconSVG，'",
                        "SVGIconcolor",
                        "AISVG"
                    )
                ),
                TutorialSection(
                    title = "TailwindCSS？",
                    content = """
TailwindCSS（Utility-First）CSS，Build。

**Tailwind：**
- ****：NoneCSS
- ****：
- ****： `md:`, `lg:`
- ****：`hover:`, `focus:`, `dark:`

**：**
- ：`p-4`(padding), `m-2`(margin), `gap-4`
- ：`bg-blue-500`, `text-white`, `border-gray-200`
- ：`flex`, `grid`, `items-center`, `justify-between`
- ：`w-full`, `h-screen`, `max-w-md`
- ：`rounded`, `rounded-lg`, `rounded-full`

**：**
CDN：
                    """.trimIndent(),
                    codeExample = """
<!DOCTYPE html>
<html>
<head>
    <!-- TailwindCSS CDN -->
    <script src="https://cdn.tailwindcss.com"></script>
</head>
<body class="bg-gray-100 min-h-screen flex items-center justify-center">
    <div class="bg-white p-8 rounded-xl shadow-lg max-w-md">
        <h1 class="text-2xl font-bold text-gray-800 mb-4">
            
        </h1>
        <p class="text-gray-600 mb-6">
            TailwindCSS。
        </p>
        <button class="w-full bg-blue-500 hover:bg-blue-600 text-white font-medium py-2 px-4 rounded-lg transition">
            
        </button>
    </div>
</body>
</html>
                    """.trimIndent(),
                    tips = listOf(
                        "AI 'TailwindCSS CDN'",
                        "Tailwind",
                        "， 'hover:bg-blue-600 transition'"
                    )
                )
            )
        ),

        // ===== ： =====
        TutorialChapter(
            id = "design-styles",
            title = "",
            icon = "Palette",
            sections = listOf(
                TutorialSection(
                    title = "？",
                    content = """
，、、、。、。

**：**
- ****：、、、
- ****：、、、
- ****：、vs
- ****：、、、
- ****：、

**：**
，AI。：
- ：《》
- ：《》
- ：
- ：
                    """.trimIndent(),
                    tips = listOf(
                        "'Web《》'",
                        "AI",
                        "：''"
                    )
                ),
                TutorialSection(
                    title = "",
                    content = """
AI，，。

**：**
- **《》**：、、
- **《》**：Glow、、
- **《》**：、、
- **《》**：、

**：**
- ****：、、
- ****：、
- ****：、

**：**
- ****：、、
- **Spotify**：、
- **2077**：Warning、
                    """.trimIndent(),
                    tips = listOf(
                        "AI：'《》'",
                        "：''",
                        "：''"
                    )
                ),
                TutorialSection(
                    title = "",
                    content = """
Current，。

**（Glassmorphism）**
，。
：`backdrop-filter: blur()`, 

**（Neumorphism）**
/。
：（/），

****
。
：`linear-gradient`, 

**Dark Mode**
。
：，，Glow

****
Subtle。
：hover，，
                    """.trimIndent(),
                    codeExample = """
/*  */
.glass {
    background: rgba(255, 255, 255, 0.2);
    backdrop-filter: blur(10px);
    border: 1px solid rgba(255, 255, 255, 0.3);
    border-radius: 16px;
}

/*  */
.neumorphic {
    background: #e0e5ec;
    box-shadow: 
        8px 8px 16px #b8bcc2,
        -8px -8px 16px #ffffff;
    border-radius: 12px;
}
                    """.trimIndent(),
                    tips = listOf(
                        "''，AIApp",
                        "：'+'"
                    )
                )
            )
        ),

        // ===== ： =====
        TutorialChapter(
            id = "interaction",
            title = "",
            icon = "TouchApp",
            sections = listOf(
                TutorialSection(
                    title = "？",
                    content = """
（Interaction）。、。

**：**

**1. **
。
- 
- 
- 

**2. **
。
- 
- Notice
- Success/FailedNotice

**3. **
。
- 
- 

**4. **
。
- 
- 
                    """.trimIndent(),
                    tips = listOf(
                        "AI：'hoveractive'",
                        "AI：'SuccessNotice'"
                    )
                ),
                TutorialSection(
                    title = "CSS",
                    content = """
，。

**（Transition）**
。
- ：hover、
- ：`transition: all 0.3s ease`

**（Animation）**
、Loop。
- ：、
- ：`animation`, `@keyframes`

****
（GPU）：
- `transform`（、、）
- `opacity`（Opacity）
- `width`、`height`、`margin`
                    """.trimIndent(),
                    codeExample = """
/*  */
.button {
    background: #3B82F6;
    color: white;
    padding: 12px 24px;
    border-radius: 8px;
    transition: all 0.2s ease;
    transform: translateY(0);
}

.button:hover {
    background: #2563EB;
    transform: translateY(-2px);
    box-shadow: 0 4px 12px rgba(59, 130, 246, 0.4);
}

.button:active {
    transform: translateY(0);
}

/*  */
@keyframes spin {
    to { transform: rotate(360deg); }
}

.loading {
    width: 24px;
    height: 24px;
    border: 3px solid #e5e7eb;
    border-top-color: #3B82F6;
    border-radius: 50%;
    animation: spin 1s linear infinite;
}
                    """.trimIndent(),
                    tips = listOf(
                        "''",
                        "'transform'",
                        "''"
                    )
                ),
                TutorialSection(
                    title = "",
                    content = """
Web。

**：**

**1. **
```css
@media (max-width: 768px) {
    .sidebar { display: none; }
}
```

**2. **
- `%` - 
- `vw/vh` - 
- `rem` - 
- `em` - Current

**3. **
- Flexbox: `flex-wrap: wrap`
- Grid: `grid-template-columns: repeat(auto-fit, minmax(300px, 1fr))`

**：**
- ：< 640px
- ：640px - 1024px
- ：> 1024px
                    """.trimIndent(),
                    tips = listOf(
                        "AI：''",
                        "''",
                        "'，'"
                    )
                )
            )
        ),

        // ===== ：Notice =====
        TutorialChapter(
            id = "prompting",
            title = "Notice",
            icon = "AutoAwesome",
            sections = listOf(
                TutorialSection(
                    title = "Notice？",
                    content = """
NoticeAI，。

**Notice：**

**1. **
"Login"

**2. **
"，"

**3. **
"TailwindCSS，"

**4. **
"Username、Password，，Login"

**5. **
"hover，focus"

**：**
"Login，，。TailwindCSS CDN。Email、Password，，Login，'Password''Register'Link。。"
                    """.trimIndent(),
                    tips = listOf(
                        "，",
                        "，",
                        "，"
                    )
                ),
                TutorialSection(
                    title = "Notice",
                    content = """
Notice：

**：**
"Create[]，[]。[]。：[]。：[]。"

**：**
"[]，[]。：[]。：[]。"

**：**
"Current，[]。[]。"

**：**
"Current[]，，[]。"
                    """.trimIndent(),
                    codeExample = """
// Notice

// 1. 
"Create，。TailwindCSS。
：、（++CTA）、
、、。，。"

// 2. 
"，，。
：、、、。
Glow。"

// 3. 
"，。
。"

// 4. 
"，。
，。"
                    """.trimIndent(),
                    tips = listOf(
                        "SaveNotice",
                        "",
                        "Notice"
                    )
                ),
                TutorialSection(
                    title = "Error",
                    content = """
NoticeError：

**❌ **
"Web"
→ AI""

**✅ **
"Web，，"

---

**❌ **
""
→ ，AINone

**✅ **
"，、、、"

---

**❌ **
"，"
→ 

**✅ **
"，"

---

**❌ AI**
""
→ AI

**✅ **
"''"
                    """.trimIndent(),
                    tips = listOf(
                        "AI，",
                        "",
                        ""
                    )
                )
            )
        ),

        // ===== ： =====
        TutorialChapter(
            id = "examples",
            title = "",
            icon = "Code",
            sections = listOf(
                TutorialSection(
                    title = "1：",
                    content = """
****：Create

**Notice：**
"CreateSaaS，。

：
1.  - Logo、Link、CTA
2.  - 、、（+）、Screenshot
3.  - Icon++
4.  - ，
5. FAQ - 
6.  - Link、Icon、

：
- TailwindCSS
- 
- 
- IconSVG"
                    """.trimIndent(),
                    tips = listOf(
                        "",
                        "",
                        "CTA"
                    )
                ),
                TutorialSection(
                    title = "2：",
                    content = """
****：Create

**Notice：**
"Create，。

：
- ：（Icon+）
- ：、Icon、
- ：

（CSS，）：
1.  x4 - Icon、、、
2.  - SVG
3.  - 5
4.  - SVG

：
- //
- Glow
- "
                    """.trimIndent(),
                    tips = listOf(
                        "",
                        "SVG",
                        "Glow"
                    )
                ),
                TutorialSection(
                    title = "3：",
                    content = """
****：CreateHTML5

**Notice：**
"Create，。

：
- Canvas
- WASD
- 、
- 
- Current
- /
- 

：
- 
- 、
- 
- 
- 

：（）
- 
- "
                    """.trimIndent(),
                    tips = listOf(
                        "",
                        "CanvasLoop",
                        ""
                    )
                ),
                TutorialSection(
                    title = "4：",
                    content = """
****：Create

**Notice：**
"CreateRegister，，。

：
1.  - Email、Password、Password
2.  - 、、
3. Settings - 、
4.  - Success、

：
- （Current）
- /
- （Email、Password、）
- ErrorNotice
- Password
- 

：
- 
- focus
- Error
- loading"
                    """.trimIndent(),
                    tips = listOf(
                        "",
                        "",
                        ""
                    )
                )
            )
        )
    )

    /**
     * ID
     */
    fun getChapterById(id: String): TutorialChapter? = chapters.find { it.id == id }

    /**
     * Notice（Copy）
     */
    val quickPrompts: List<String> get() = listOf(
        com.webtoapp.core.i18n.AppStringsProvider.current().quickPrompt1,
        com.webtoapp.core.i18n.AppStringsProvider.current().quickPrompt2,
        com.webtoapp.core.i18n.AppStringsProvider.current().quickPrompt3,
        com.webtoapp.core.i18n.AppStringsProvider.current().quickPrompt4,
        com.webtoapp.core.i18n.AppStringsProvider.current().quickPrompt5,
        com.webtoapp.core.i18n.AppStringsProvider.current().quickPrompt6,
        com.webtoapp.core.i18n.AppStringsProvider.current().quickPrompt7,
        com.webtoapp.core.i18n.AppStringsProvider.current().quickPrompt8
    )
}


