package com.aico.mobile.data.api

import java.io.IOException

open class ApiException(val status: Int, message: String) : IOException(message)

class UnauthorizedException(message: String) : ApiException(401, message)
