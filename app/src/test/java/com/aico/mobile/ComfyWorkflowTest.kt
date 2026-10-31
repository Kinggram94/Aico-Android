package com.aico.mobile

import com.aico.mobile.data.comfyui.ComfyWorkflow
import com.aico.mobile.data.comfyui.FieldKind
import com.aico.mobile.data.comfyui.LoraSetting
import com.aico.mobile.data.comfyui.ModelOptionSource
import com.aico.mobile.data.comfyui.WorkflowDraft
import com.aico.mobile.data.comfyui.buildPrompt
import com.aico.mobile.data.comfyui.inferWorkflow
import com.aico.mobile.ui.comfyui.withModelValue
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ComfyWorkflowTest {

    private fun sampleApi(): JsonObject = Json.parseToJsonElement(
        """
        {
          "3": {
            "class_type": "KSampler",
            "_meta": {"title": "K采样器"},
            "inputs": {
              "seed": 42,
              "steps": 20,
              "cfg": 7.5,
              "sampler_name": "euler",
              "scheduler": "normal",
              "denoise": 1.0,
              "model": ["11", 0],
              "positive": ["6", 0],
              "negative": ["7", 0],
              "latent_image": ["5", 0]
            }
          },
          "4": {
            "class_type": "CheckpointLoaderSimple",
            "_meta": {"title": "加载检查点"},
            "inputs": {"ckpt_name": "sd15.safetensors"}
          },
          "5": {
            "class_type": "EmptyLatentImage",
            "inputs": {"width": 512, "height": 768, "batch_size": 1}
          },
          "6": {
            "class_type": "CLIPTextEncode",
            "_meta": {"title": "正向"},
            "inputs": {"text": "a cat", "clip": ["4", 1]}
          },
          "7": {
            "class_type": "CLIPTextEncode",
            "_meta": {"title": "负向"},
            "inputs": {"text": "blurry", "clip": ["4", 1]}
          },
          "8": {
            "class_type": "VAELoader",
            "inputs": {"vae_name": "vae.pt"}
          },
          "9": {
            "class_type": "SaveImage",
            "inputs": {"filename_prefix": "ComfyUI", "images": ["10", 0]}
          },
          "10": {
            "class_type": "LoadImage",
            "inputs": {"image": "input.png", "upload": "image"}
          },
          "11": {
            "class_type": "LoraLoader",
            "inputs": {
              "lora_name": "style.safetensors",
              "strength_model": 1.0,
              "strength_clip": 1.0,
              "model": ["4", 0],
              "clip": ["4", 1]
            }
          }
        }
        """.trimIndent()
    ).jsonObject

    private fun sampleWorkflow(): ComfyWorkflow {
        val api = sampleApi()
        return ComfyWorkflow(
            id = "w1",
            name = "测试工作流",
            apiJson = api,
            definition = inferWorkflow(api),
            createdAt = 1L,
            updatedAt = 2L,
        )
    }

    private fun JsonObject.input(nodeId: String, name: String): JsonElement =
        this[nodeId]!!.jsonObject["inputs"]!!.jsonObject[name]!!

    @Test
    fun infers_prompt_negative_size_and_sampler() {
        val definition = sampleWorkflow().definition

        assertEquals("6", definition.positive?.nodeId)
        assertEquals("text", definition.positive?.inputName)
        assertEquals(FieldKind.TEXT, definition.positive?.kind)
        assertEquals("a cat", definition.positive?.currentValue?.jsonPrimitive?.content)
        assertEquals("7", definition.negative?.nodeId)
        assertEquals("blurry", definition.negative?.currentValue?.jsonPrimitive?.content)

        assertEquals(1, definition.images.size)
        assertEquals("10", definition.images.single().nodeId)
        assertEquals("image", definition.images.single().inputName)

        assertEquals(512, definition.size?.width?.currentValue?.jsonPrimitive?.intOrNull)
        assertEquals(768, definition.size?.height?.currentValue?.jsonPrimitive?.intOrNull)
        assertEquals(1, definition.batch?.currentValue?.jsonPrimitive?.intOrNull)

        assertEquals("3", definition.seed?.nodeId)
        assertEquals("seed", definition.seed?.inputName)
        assertEquals(42L, definition.seed?.currentValue?.jsonPrimitive?.longOrNull)
        assertEquals(20, definition.steps?.currentValue?.jsonPrimitive?.intOrNull)
        assertEquals(7.5, definition.cfg?.currentValue?.jsonPrimitive?.doubleOrNull!!, 0.0001)
        assertEquals("euler", definition.sampler?.currentValue?.jsonPrimitive?.content)
        assertEquals("normal", definition.scheduler?.currentValue?.jsonPrimitive?.content)
    }

    @Test
    fun infers_qwen_prompt_and_dedicated_negative_prompt() {
        val api = Json.parseToJsonElement(
            """
            {
              "10": {
                "class_type": "QwenImage21FastSampler",
                "inputs": {
                  "seed": 7,
                  "steps": 8,
                  "cfg": 1.0,
                  "sampler_name": "euler",
                  "scheduler": "simple",
                  "positive": ["20", 0],
                  "negative": ["21", 0],
                  "latent_image": ["40", 0]
                }
              },
              "20": {
                "class_type": "TextEncodeQwenImage21",
                "inputs": {
                  "prompt": "draw a cat",
                  "negative_prompt": "blurry, watermark",
                  "clip": ["30", 0]
                }
              },
              "21": {
                "class_type": "TextEncodeQwenImage21",
                "inputs": {"prompt": "", "negative_prompt": "", "clip": ["30", 0]}
              },
              "30": {"class_type": "CLIPLoader", "inputs": {"clip_name": "qwen.safetensors"}},
              "40": {
                "class_type": "EmptyLatentImage",
                "inputs": {"width": 1024, "height": 1024, "batch_size": 1}
              },
              "50": {
                "class_type": "SaveImage",
                "inputs": {"filename_prefix": "ComfyUI", "images": ["10", 0]}
              }
            }
            """.trimIndent()
        ).jsonObject

        val definition = inferWorkflow(api)
        assertEquals("20", definition.positive?.nodeId)
        assertEquals("prompt", definition.positive?.inputName)
        assertEquals("draw a cat", definition.positive?.currentValue?.jsonPrimitive?.content)
        assertEquals("20", definition.negative?.nodeId)
        assertEquals("negative_prompt", definition.negative?.inputName)
        assertEquals("blurry, watermark", definition.negative?.currentValue?.jsonPrimitive?.content)
        assertTrue(
            definition.generic.none { it.nodeId == "20" && it.inputName == "negative_prompt" },
        )
    }

    @Test
    fun infers_models_loras_and_outputs() {
        val definition = sampleWorkflow().definition

        assertEquals(2, definition.models.size)
        val checkpoint = definition.models.first { it.inputName == "ckpt_name" }
        assertEquals("4", checkpoint.nodeId)
        assertEquals(ModelOptionSource.CHECKPOINTS, checkpoint.optionsSource)
        assertEquals("sd15.safetensors", checkpoint.currentValue.jsonPrimitive.content)
        assertEquals(ModelOptionSource.VAE, definition.models.first { it.inputName == "vae_name" }.optionsSource)

        val lora = definition.loras.single()
        assertEquals("11", lora.nodeId)
        assertEquals("style.safetensors", lora.currentValue.jsonPrimitive.content)
        assertEquals(1.0, lora.strengthModel?.currentValue?.jsonPrimitive?.doubleOrNull!!, 0.0001)
        assertNotNull(lora.strengthClip)

        assertEquals(listOf("9"), definition.outputs)
    }

    @Test
    fun exposes_remaining_literals_as_generic_fields_only() {
        val generic = sampleWorkflow().definition.generic.associateBy { it.key }

        assertTrue(generic.containsKey("3/denoise"))
        assertTrue(generic.containsKey("9/filename_prefix"))
        assertFalse(generic.containsKey("10/upload"))
        assertFalse(generic.containsKey("10/image"))
        assertFalse(generic.containsKey("4/ckpt_name"))
        assertFalse(generic.containsKey("3/positive"))
        assertFalse(generic.containsKey("3/model"))
    }

    @Test
    fun rejects_ui_format_with_export_hint() {
        val ui = Json.parseToJsonElement("""{"nodes":[],"links":[],"version":0.4}""").jsonObject
        val error = assertThrows(IllegalArgumentException::class.java) { inferWorkflow(ui) }
        assertTrue(error.message!!.contains("请在 ComfyUI 里导出 API 格式工作流"))
    }

    @Test
    fun rejects_workflow_without_output() {
        val api = Json.parseToJsonElement(
            """{"1":{"class_type":"KSampler","inputs":{"seed":1}}}"""
        ).jsonObject
        val error = assertThrows(IllegalArgumentException::class.java) { inferWorkflow(api) }
        assertTrue(error.message!!.contains("输出节点"))
    }

    @Test
    fun falls_back_to_first_and_second_text_encoder() {
        val api = Json.parseToJsonElement(
            """
            {
              "1": {"class_type": "CLIPTextEncode", "inputs": {"text": "first"}},
              "2": {"class_type": "CLIPTextEncode", "inputs": {"text": "second"}},
              "3": {"class_type": "CheckpointLoaderSimple", "inputs": {"ckpt_name": "m.safetensors"}},
              "4": {"class_type": "PreviewImage", "inputs": {"images": ["3", 0]}}
            }
            """.trimIndent()
        ).jsonObject
        val definition = inferWorkflow(api)
        assertEquals("1", definition.positive?.nodeId)
        assertEquals("2", definition.negative?.nodeId)
        assertEquals(listOf("4"), definition.outputs)
    }

    @Test
    fun build_prompt_applies_draft_and_preserves_links() {
        val workflow = sampleWorkflow()
        val draft = WorkflowDraft(
            prompt = "a dog",
            negative = "lowres",
            images = mapOf("10" to "ref.png"),
            width = 1024,
            height = 1024,
            batch = 2,
            seed = 1234L,
            steps = 30,
            cfg = 5.5,
            sampler = "dpmpp_2m",
            scheduler = "karras",
            models = mapOf("4/ckpt_name" to "new.safetensors", "8/vae_name" to "new.vae"),
            loras = mapOf("11" to LoraSetting(enabled = true, strength = 0.6)),
            extra = mapOf("9/filename_prefix" to JsonPrimitive("Aico")),
        )

        val prompt = buildPrompt(workflow, draft)

        assertEquals("a dog", prompt.input("6", "text").jsonPrimitive.content)
        assertEquals("lowres", prompt.input("7", "text").jsonPrimitive.content)
        assertEquals(1024, prompt.input("5", "width").jsonPrimitive.intOrNull)
        assertEquals(1024, prompt.input("5", "height").jsonPrimitive.intOrNull)
        assertEquals(2, prompt.input("5", "batch_size").jsonPrimitive.intOrNull)
        assertEquals(1234L, prompt.input("3", "seed").jsonPrimitive.longOrNull)
        assertEquals(30, prompt.input("3", "steps").jsonPrimitive.intOrNull)
        assertEquals(5.5, prompt.input("3", "cfg").jsonPrimitive.doubleOrNull!!, 0.0001)
        assertEquals("dpmpp_2m", prompt.input("3", "sampler_name").jsonPrimitive.content)
        assertEquals("karras", prompt.input("3", "scheduler").jsonPrimitive.content)
        assertEquals("ref.png", prompt.input("10", "image").jsonPrimitive.content)
        assertEquals("new.safetensors", prompt.input("4", "ckpt_name").jsonPrimitive.content)
        assertEquals("new.vae", prompt.input("8", "vae_name").jsonPrimitive.content)
        assertEquals(0.6, prompt.input("11", "strength_model").jsonPrimitive.doubleOrNull!!, 0.0001)
        assertEquals(0.6, prompt.input("11", "strength_clip").jsonPrimitive.doubleOrNull!!, 0.0001)
        assertEquals("Aico", prompt.input("9", "filename_prefix").jsonPrimitive.content)

        // Links must survive untouched.
        assertEquals("""["11",0]""", prompt.input("3", "model").toString())
        assertEquals("""["6",0]""", prompt.input("3", "positive").toString())
        assertEquals("""["5",0]""", prompt.input("3", "latent_image").toString())

        // The source workflow is immutable.
        assertEquals("a cat", workflow.apiJson.input("6", "text").jsonPrimitive.content)
        assertEquals(512, workflow.apiJson.input("5", "width").jsonPrimitive.intOrNull)
    }

    @Test
    fun build_prompt_skips_unset_draft_fields() {
        val workflow = sampleWorkflow()
        val prompt = buildPrompt(workflow, WorkflowDraft())

        assertEquals("a cat", prompt.input("6", "text").jsonPrimitive.content)
        assertEquals(42L, prompt.input("3", "seed").jsonPrimitive.longOrNull)
        assertEquals("input.png", prompt.input("10", "image").jsonPrimitive.content)
        assertEquals("""["4",0]""", prompt.input("11", "model").toString())
    }

    @Test
    fun disabled_lora_zeroes_weights() {
        val prompt = buildPrompt(
            sampleWorkflow(),
            WorkflowDraft(loras = mapOf("11" to LoraSetting(enabled = false))),
        )
        assertEquals(0.0, prompt.input("11", "strength_model").jsonPrimitive.doubleOrNull!!, 0.0001)
        assertEquals(0.0, prompt.input("11", "strength_clip").jsonPrimitive.doubleOrNull!!, 0.0001)
    }

    @Test
    fun workflow_round_trips_through_store_json() {
        val workflow = sampleWorkflow()
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val decoded = json.decodeFromString<ComfyWorkflow>(json.encodeToString(workflow))
        assertEquals(workflow, decoded)
    }

    @Test
    fun model_values_match_draft_key_format() {
        val definition = sampleWorkflow().definition
        assertTrue(definition.models.all { it.key == "${it.nodeId}/${it.inputName}" })
        assertEquals("4/ckpt_name", definition.models.first().key)
    }

    @Test
    fun model_edit_updates_api_json_and_definition() {
        val workflow = sampleWorkflow()
        val model = workflow.definition.models.first { it.nodeId == "4" }

        val updated = workflow.withModelValue(model, "sdxl.safetensors")

        assertEquals("sdxl.safetensors", updated.apiJson.input("4", "ckpt_name").jsonPrimitive.content)
        assertEquals("sdxl.safetensors", updated.definition.models.first { it.nodeId == "4" }.currentValue.jsonPrimitive.content)
        assertEquals("sd15.safetensors", workflow.apiJson.input("4", "ckpt_name").jsonPrimitive.content)
    }

    @Test
    fun model_edit_preserves_links_and_updates_only_target_literal() {
        val workflow = sampleWorkflow()
        val model = workflow.definition.models.first { it.nodeId == "4" }

        val updated = workflow.withModelValue(model, "sdxl.safetensors")

        assertEquals("""["11",0]""", updated.apiJson.input("3", "model").toString())
        assertEquals("""["6",0]""", updated.apiJson.input("3", "positive").toString())
        assertEquals("style.safetensors", updated.apiJson.input("11", "lora_name").jsonPrimitive.content)
    }

    @Test
    fun captures_custom_multi_prompt_nodes() {
        val api = Json.parseToJsonElement(
            """
            {
              "1": {
                "class_type": "KSampler",
                "inputs": {
                  "seed": 1, "steps": 20, "cfg": 7.0,
                  "sampler_name": "euler", "scheduler": "normal",
                  "positive": ["10", 0], "negative": ["7", 0], "latent_image": ["5", 0]
                }
              },
              "10": {
                "class_type": "TextEncodeKrea2OstrisEdit",
                "_meta": {"title": "主提示词"},
                "inputs": {"prompt": "a girl"}
              },
              "11": {
                "class_type": "AUSBOSS_Nodes_Text",
                "_meta": {"title": "放大提示词"},
                "inputs": {"text": "4k details"}
              },
              "12": {
                "class_type": "LayerUtility: TextBox",
                "_meta": {"title": "服装提示词"},
                "inputs": {"text": "red dress"}
              },
              "7": {"class_type": "CLIPTextEncode", "inputs": {"text": "blurry"}},
              "5": {"class_type": "EmptyLatentImage", "inputs": {"width": 512, "height": 512, "batch_size": 1}},
              "8": {"class_type": "SaveImage", "inputs": {"filename_prefix": "ComfyUI", "images": ["1", 0]}}
            }
            """.trimIndent()
        ).jsonObject

        val definition = inferWorkflow(api)
        assertEquals("10", definition.positive?.nodeId)
        assertEquals("prompt", definition.positive?.inputName)
        assertEquals(
            setOf("11/text", "12/text"),
            definition.extraPrompts.map { it.key }.toSet(),
        )
        assertFalse(definition.generic.any { it.key == "11/text" || it.key == "12/text" })

        val workflow = ComfyWorkflow(
            id = "multi",
            name = "多提示词",
            apiJson = api,
            definition = definition,
            createdAt = 0,
            updatedAt = 0,
        )
        val prompt = buildPrompt(
            workflow,
            WorkflowDraft(
                prompt = "new main",
                extra = mapOf(
                    "11/text" to JsonPrimitive("sharp"),
                    "12/text" to JsonPrimitive("blue coat"),
                ),
            ),
        )
        assertEquals("new main", prompt.input("10", "prompt").jsonPrimitive.content)
        assertEquals("sharp", prompt.input("11", "text").jsonPrimitive.content)
        assertEquals("blue coat", prompt.input("12", "text").jsonPrimitive.content)
    }

    @Test
    fun follows_primitive_string_sources_for_linked_prompts() {
        val api = Json.parseToJsonElement(
            """
            {
              "1": {
                "class_type": "KSampler",
                "inputs": {
                  "seed": 1, "steps": 8, "cfg": 1.0,
                  "sampler_name": "euler", "scheduler": "simple",
                  "positive": ["10", 0], "negative": ["7", 0], "latent_image": ["5", 0]
                }
              },
              "10": {
                "class_type": "TextEncodeKrea2OstrisEdit",
                "_meta": {"title": "主提示词"},
                "inputs": {"prompt": ["20", 0], "clip": ["30", 0]}
              },
              "20": {"class_type": "PrimitiveString", "inputs": {"value": "a girl"}},
              "11": {
                "class_type": "AUSBOSS_Nodes_Text",
                "_meta": {"title": "放大提示词"},
                "inputs": {"text": "4k details"}
              },
              "7": {"class_type": "CLIPTextEncode", "inputs": {"text": "blurry"}},
              "30": {"class_type": "CLIPLoader", "inputs": {"clip_name": "qwen.safetensors"}},
              "5": {"class_type": "EmptyLatentImage", "inputs": {"width": 512, "height": 512, "batch_size": 1}},
              "8": {"class_type": "SaveImage", "inputs": {"filename_prefix": "ComfyUI", "images": ["1", 0]}}
            }
            """.trimIndent()
        ).jsonObject

        val definition = inferWorkflow(api)
        assertEquals("20", definition.positive?.nodeId)
        assertEquals("value", definition.positive?.inputName)
        assertEquals("a girl", definition.positive?.currentValue?.jsonPrimitive?.content)
        assertEquals(setOf("11/text"), definition.extraPrompts.map { it.key }.toSet())
        assertEquals("7", definition.negative?.nodeId)
    }

    @Test
    fun exposes_every_prompt_port_on_custom_text_nodes() {
        val api = Json.parseToJsonElement(
            """
            {
              "1": {
                "class_type": "KSampler",
                "inputs": {
                  "seed": 1, "steps": 8, "cfg": 1.0,
                  "sampler_name": "euler", "scheduler": "simple",
                  "positive": ["10", 0], "negative": ["7", 0], "latent_image": ["5", 0]
                }
              },
              "10": {"class_type": "CLIPTextEncode", "inputs": {"text": "main prompt"}},
              "20": {
                "class_type": "KreaPromptPack",
                "_meta": {"title": "扩展提示词"},
                "inputs": {"style": "golden sunset", "detail": "sharp focus", "strength": 0.6}
              },
              "7": {"class_type": "CLIPTextEncode", "inputs": {"text": "blurry"}},
              "5": {"class_type": "EmptyLatentImage", "inputs": {"width": 512, "height": 512, "batch_size": 1}},
              "8": {"class_type": "SaveImage", "inputs": {"filename_prefix": "ComfyUI", "images": ["1", 0]}}
            }
            """.trimIndent()
        ).jsonObject

        val definition = inferWorkflow(api)
        assertEquals("10", definition.positive?.nodeId)
        assertEquals(
            setOf("20/style", "20/detail"),
            definition.extraPrompts.map { it.key }.toSet(),
        )
    }

    @Test
    fun follows_conditioning_combine_for_multiple_positive_prompts() {
        val api = Json.parseToJsonElement(
            """
            {
              "1": {
                "class_type": "KSampler",
                "inputs": {
                  "seed": 1, "steps": 8, "cfg": 1.0,
                  "sampler_name": "euler", "scheduler": "simple",
                  "positive": ["18", 0], "negative": ["8", 0], "latent_image": ["5", 0]
                }
              },
              "7": {"class_type": "CLIPTextEncode", "_meta": {"title": "主提示词"}, "inputs": {"text": "greenhouse"}},
              "17": {"class_type": "CLIPTextEncode", "_meta": {"title": "风格提示词"}, "inputs": {"text": "golden sunlight"}},
              "18": {
                "class_type": "ConditioningCombine",
                "inputs": {"conditioning_1": ["7", 0], "conditioning_2": ["17", 0]}
              },
              "8": {"class_type": "ConditioningZeroOut", "inputs": {"conditioning": ["17", 0]}},
              "5": {"class_type": "EmptyLatentImage", "inputs": {"width": 512, "height": 512, "batch_size": 1}},
              "9": {"class_type": "SaveImage", "inputs": {"filename_prefix": "x", "images": ["1", 0]}}
            }
            """.trimIndent()
        ).jsonObject

        val definition = inferWorkflow(api)
        assertEquals("7", definition.positive?.nodeId)
        assertEquals(null, definition.negative)
        val extra = definition.extraPrompts.single { it.nodeId == "17" }
        assertEquals("text", extra.inputName)
        assertEquals("golden sunlight", extra.currentValue.jsonPrimitive.content)
    }

    @Test
    fun lora_override_can_change_file_and_split_weights() {
        val prompt = buildPrompt(
            sampleWorkflow(),
            WorkflowDraft(
                loras = mapOf(
                    "11" to LoraSetting(
                        enabled = true,
                        strength = 0.4,
                        clipStrength = 0.8,
                        name = "new-lora.safetensors",
                    ),
                ),
            ),
        )
        assertEquals(
            "new-lora.safetensors",
            prompt.input("11", "lora_name").jsonPrimitive.content,
        )
        assertEquals(0.4, prompt.input("11", "strength_model").jsonPrimitive.doubleOrNull!!, 0.0001)
        assertEquals(0.8, prompt.input("11", "strength_clip").jsonPrimitive.doubleOrNull!!, 0.0001)
    }
}
