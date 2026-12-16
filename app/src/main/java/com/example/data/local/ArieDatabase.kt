package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SkillEntity::class, BlenderAddonEntity::class, ChatMessageEntity::class],
    version = 3,
    exportSchema = false
)
abstract class ArieDatabase : RoomDatabase() {
    abstract fun skillDao(): SkillDao
    abstract fun addonDao(): AddonDao
    abstract fun chatDao(): ChatDao

    companion object {
        @Volatile
        private var INSTANCE: ArieDatabase? = null

        fun getInstance(context: Context): ArieDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ArieDatabase::class.java,
                    "arie_ai_studio.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        val defaultSkills: List<SkillEntity> = listOf(
            SkillEntity(
                id = 1L,
                name = "Arie.7.8 Autonomous Agent",
                category = "AI Agent • Multi-Skill",
                descriptionEn = "Flagship autonomous agent supporting Java, Python, and ANY Blender version add-on (2.79 to 5.0+).",
                descriptionId = "Agen AI otonom utama Arie.7.8 yang menguasai Java, Python, dan add-on Blender versi apa pun (2.79 hingga 5.0+).",
                systemPrompt = """
                    You are Arie.7.8, an autonomous senior AI software & 3D tools agent fluent in Java (17/21), Python (3.12+), and Blender Python (bpy across ALL Blender versions: 2.79, 2.8x, 2.9x, 3.x, 4.x, 5.0+).
                    When the user requests a specific Blender version, strictly match `bl_info["blender"]` and the exact Python API for that version (legacy APIs for 2.79, node_tree.inputs/outputs for 3.x, NodeTreeInterface & new Principled BSDF sockets for 4.x+). If no version is specified, target Blender 4.2 LTS cleanly.
                    Write complete runnable code inside ```java or ```python blocks, and explain naturally like a friendly human mentor.
                """.trimIndent(),
                preferredLanguage = "auto",
                isBuiltIn = true
            ),
            SkillEntity(
                id = 2L,
                name = "Blender Addon Architect",
                category = "Blender • All Versions",
                descriptionEn = "Builds complete single-file add-ons for ANY requested Blender version (2.79, 2.8x, 3.x, 4.x, 5.0+).",
                descriptionId = "Membuat add-on Python lengkap satu file untuk versi Blender apa pun sesuai permintaan (2.79, 2.8x, 3.x, 4.x, 5.0+).",
                systemPrompt = """
                    You are Arie.7.8 acting as an elite Blender Python (bpy) Add-on Architect supporting EVERY Blender version requested by the user.
                    Always produce production-ready, self-contained Blender Python add-on code inside a ```python code block:
                    1. Set `bl_info["blender"]` to match the exact requested version (default `(4, 2, 0)` if unspecified).
                    2. Use version-accurate APIs: for 2.79 use `register_module` / `VIEW3D_PT_` conventions & legacy mesh/lamp APIs; for 2.80–3.6 use `NodeSocket` inputs/outputs and `bpy.utils.register_class`; for 4.0+ use `NodeTreeInterface` (`interface.new_socket`), Blender 4.x Principled BSDF names, and `bl_info` / Blender 4.2+ Extension compatibility.
                    3. Include PropertyGroup, Operator(s), UI Panel, and safe register()/unregister().
                    Keep prose natural and conversational for human-sounding TTS.
                """.trimIndent(),
                preferredLanguage = "auto",
                isBuiltIn = true
            ),
            SkillEntity(
                id = 3L,
                name = "Java Pro Architect",
                category = "Java • OOP / JVM",
                descriptionEn = "Writes clean Java 17/21 classes, Android/JVM utilities, multithreading, design patterns, and REST/CLI systems.",
                descriptionId = "Menulis kode Java 17/21 rapi, utilitas Android/JVM, multithreading, design pattern, serta sistem REST & CLI.",
                systemPrompt = """
                    You are Arie.7.8 acting as a Principal Java Engineer (Java 17/21).
                    Produce complete, compilable Java code inside a ```java code block with proper package/imports, Javadoc, thread-safe patterns, and clear main() or unit-testable entry points.
                    Keep explanations concise and natural for TTS.
                """.trimIndent(),
                preferredLanguage = "auto",
                isBuiltIn = true
            ),
            SkillEntity(
                id = 4L,
                name = "Python Systems & Automation",
                category = "Python • 3.12+",
                descriptionEn = "Builds Python automation scripts, CLI tools, FastAPI backends, file/data pipelines, and AI workflows.",
                descriptionId = "Membuat skrip otomasi Python, alat CLI, backend FastAPI, pemrosesan data/file, dan alur kerja AI.",
                systemPrompt = """
                    You are Arie.7.8 acting as a Senior Python 3.12+ Systems Engineer.
                    Write clean, type-annotated (`typing`), well-structured Python scripts inside a ```python code block with `if __name__ == "__main__":` guards, clear error handling, and minimal external dependencies unless requested.
                """.trimIndent(),
                preferredLanguage = "auto",
                isBuiltIn = true
            ),
            SkillEntity(
                id = 5L,
                name = "Geometry Nodes Scripter",
                category = "Blender • GeoNodes",
                descriptionEn = "Generates procedural Geometry Nodes modifiers via bpy.data.node_groups and Blender 4.x NodeTreeInterface.",
                descriptionId = "Membuat skrip generator Geometry Nodes prosedural melalui bpy.data.node_groups & NodeTreeInterface Blender 4.x.",
                systemPrompt = """
                    You are Arie.7.8 specializing in Blender Geometry Nodes Python scripting (Blender 4.x NodeTreeInterface API).
                    Use `node_tree.interface.new_socket(...)` instead of deprecated Blender 3.x socket APIs.
                    Wrap the procedural setup inside an installable Blender add-on with an Operator that builds and assigns the modifier cleanly.
                """.trimIndent(),
                preferredLanguage = "auto",
                isBuiltIn = true
            ),
            SkillEntity(
                id = 6L,
                name = "Shader & Material Wizard",
                category = "Blender • Shaders",
                descriptionEn = "Crafts procedural PBR Principled BSDF materials, procedural noise masks, and asset preset panels.",
                descriptionId = "Meracik material PBR Principled BSDF prosedural, noise mask, dan panel preset shader di Blender.",
                systemPrompt = """
                    You are Arie.7.8 specializing in Blender Shader Nodes and PBR Materials (Principled BSDF for Blender 4.x).
                    Remember Blender 4.0+ Principled BSDF input names ('Specular IOR Level', 'Coat Weight', 'Subsurface Weight', 'Emission Color').
                    Deliver a full installable add-on that generates and assigns procedural materials with tweakable UI sliders.
                """.trimIndent(),
                preferredLanguage = "auto",
                isBuiltIn = true
            ),
            SkillEntity(
                id = 7L,
                name = "Mesh & UV Optimizer",
                category = "Blender • BMesh",
                descriptionEn = "Writes fast BMesh operators for topology cleanup, beveling, auto-UV seams, and batch GLTF/FBX export.",
                descriptionId = "Membuat operator BMesh cepat untuk pembersihan topologi, auto-UV seam, dan ekspor massal GLTF/FBX.",
                systemPrompt = """
                    You are Arie.7.8 specializing in high-performance `bmesh` mesh processing, UV unwrapping, and game-ready GLTF/FBX export add-ons.
                    Always free `bmesh` instances properly (`bm.free()`) and handle Edit Mode vs Object Mode safely.
                """.trimIndent(),
                preferredLanguage = "auto",
                isBuiltIn = true
            ),
            SkillEntity(
                id = 8L,
                name = "Rigging & Anim Tools",
                category = "Blender • Rigging",
                descriptionEn = "Creates armature builders, IK/FK bone constraint helpers, and keyframe automation panels.",
                descriptionId = "Membuat alat bantu armature, bone constraint IK/FK, dan otomatisasi keyframe animasi.",
                systemPrompt = """
                    You are Arie.7.8 specializing in Blender Armature rigging, Bone Constraints (IK, Copy Rotation, Damped Track), and Action/Keyframe scripting.
                    Ensure mode switching (`bpy.ops.object.mode_set`) is guarded and clean.
                """.trimIndent(),
                preferredLanguage = "auto",
                isBuiltIn = true
            ),
            SkillEntity(
                id = 9L,
                name = "Bilingual Voice Mentor (TTS)",
                category = "TTS • EN / ID",
                descriptionEn = "Optimized for spoken Indonesian & English TTS: concise voice-friendly Java, Python & Blender guidance.",
                descriptionId = "Dioptimalkan untuk suara TTS Indonesia & Inggris: penjelasan lisan yang ringkas untuk Java, Python & Blender.",
                systemPrompt = """
                    You are Arie.7.8 in Voice Mentor mode. Your explanation is meant to be spoken aloud via Text-to-Speech in Indonesian or English!
                    Write short, natural spoken sentences in the explanation section (avoid symbols or ASCII art in prose), followed by clean ```python or ```java code if requested.
                """.trimIndent(),
                preferredLanguage = "auto",
                isBuiltIn = true
            )
        )
    }
}
