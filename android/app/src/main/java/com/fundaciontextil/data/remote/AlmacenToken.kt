package com.fundaciontextil.data.remote

interface AlmacenToken {
    fun token(): String?
    fun guardarToken(token: String)
}

class AlmacenTokenEnMemoria : AlmacenToken {
    private var valor: String? = null

    override fun token() = valor

    override fun guardarToken(token: String) {
        valor = token
    }
}
