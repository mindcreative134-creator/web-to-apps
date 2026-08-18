package com.webtoapp.core.extension.snippets

/**
 * 
 */
data class CodeSnippetCategory(
    val id: String,
    val name: String,
    val icon: String,
    val description: String,
    val snippets: List<CodeSnippet>
)

/**
 * 
 */
data class CodeSnippet(
    val id: String,
    val name: String,
    val description: String,
    val code: String,
    val tags: List<String> = emptyList()
)

