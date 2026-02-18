//> using scala 3.8.1

//> using dep io.computenode::cyfra-foton:0.1.0-RC1
//> using dep "org.lwjgl:lwjgl:3.4.0,classifier=natives-macos-arm64"
//> using dep "org.lwjgl:lwjgl-vulkan:3.4.0,classifier=natives-macos-arm64"
//> using dep "org.lwjgl:lwjgl-vma:3.4.0,classifier=natives-macos-arm64"


import io.computenode.cyfra.dsl.{*, given}
import io.computenode.cyfra.foton.GFunction
import io.computenode.cyfra.runtime.VkCyfraRuntime
import io.computenode.cyfra.core.{GBufferRegion, GProgram}
import io.computenode.cyfra.core.layout.Layout
import io.computenode.cyfra.core.GProgram
import io.computenode.cyfra.dsl.Value.{*, given}

case class FloatLayout(
  input: GBuffer[Float32],
  size: GUniform[FloatySize],
  param: GUniform[MulParams]
) derives Layout

case class FloatySize(size: Int32) extends GStruct[FloatySize]

case class MulParams(factor: Float32) extends GStruct[MulParams]

@main def arg =
  VkCyfraRuntime.using:
      val input = (0 until 300).map(_.toFloat).toArray

      println(s"Input: ${input.take(10).mkString(", ")}...")
      println(s"Input: ${input.takeRight(10).mkString(", ")}...")

      val program = GProgram.static[Int, FloatLayout](
        layout = size => FloatLayout(GBuffer(input.size), size = GUniform[FloatySize](), param = GUniform[MulParams]()),
        dispatchSize = size => size
      ): layout =>
        val idx = GIO.invocationId

        GIO.when(idx < layout.size.read.size):
          val value = layout.input.read(idx)
          layout.input.write(idx, value * layout.param.read.factor)

      val mutArr = GBufferRegion
        .allocate[FloatLayout]
        .map: layout =>
          program.execute(input.size, layout)

      mutArr.runUnsafe(
        init = FloatLayout(
          input = GBuffer(input),
          size = GUniform(FloatySize(input.size)),
          param = GUniform(MulParams(2.0f))
        ),
        onDone = layout => layout.input.readArray(input),
      )

      println(s"Output: ${input.take(10).mkString(", ")}...")
      println(s"Output: ${input.takeRight(10).mkString(", ")}...")