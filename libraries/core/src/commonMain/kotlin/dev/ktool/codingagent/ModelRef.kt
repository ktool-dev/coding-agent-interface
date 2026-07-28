package dev.ktool.codingagent

/**
 * Reference to a model provider and model.
 *
 * @property provider The provider identifier (e.g. "openai", "anthropic").
 * @property model The model identifier within the provider.
 */
data class ModelRef(
    val provider: String,
    val model: String,
) {
    /**
     * Returns the canonical "provider/model" representation.
     */
    override fun toString(): String = "$provider/$model"

    companion object {
        /**
         * Parses a "provider/model" string into a [ModelRef].
         *
         * @throws IllegalArgumentException when the string is not in the expected format.
         */
        fun parse(value: String): ModelRef {
            require(value.count { it == '/' } == 1) {
                "Model reference must be in the format 'provider/model' but was: $value"
            }
            val provider = value.substringBefore("/").trim()
            val model = value.substringAfter("/").trim()
            require(provider.isNotEmpty() && model.isNotEmpty()) {
                "Model reference provider and model must be non-empty: $value"
            }
            return ModelRef(provider = provider, model = model)
        }
    }
}
