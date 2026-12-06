package io.github.intellij.dub.run

import com.intellij.testFramework.LightPlatform4TestCase
import junit.framework.TestCase
import org.junit.Test

class DubBuildSourceFileFilterTest : LightPlatform4TestCase() {

    @Test
    @Throws(Exception::class)
    fun `test line match correctly matching`() {
        TestCase.assertTrue("source\\package\\app.d Some Log output".matches(DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT))
        // Windows separators
        TestCase.assertTrue("source\\package\\app.d Some Log output\n".matches(DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT))
        // Unix separators
        TestCase.assertTrue("source/package/app.d Some Log output\n".matches(DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT))

    }

    @Test
    @Throws(Exception::class)
    fun `test the regex for splitting a D source path, line no, and message`() {
        TestCase.assertEquals("source\\package\\app.d",
            DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT.find("source\\package\\app.d Some Log output")!!.groupValues[1]
        )

        TestCase.assertEquals("",
            DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT.find("source\\package\\app.d Some Log output")!!.groupValues[2]
        )

        TestCase.assertEquals("Some Log output",
            DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT.find("source\\package\\app.d Some Log output")!!.groupValues[3]
        )

        TestCase.assertEquals("source\\package\\app.d",
            DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT.find("source\\package\\app.d(53,31) Some Log output")!!.groupValues[1]
        )

        TestCase.assertEquals("(53,31)",
            DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT.find("source\\package\\app.d(53,31) Some Log output")!!.groupValues[2]
        )

        TestCase.assertEquals("Some Log output",
            DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT.find("source\\package\\app.d(53,31) Some Log output")!!.groupValues[3]
        )


        TestCase.assertEquals("source\\package\\app.di",
            DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT.find("source\\package\\app.di(53,31): Some Log output")!!.groupValues[1]
        )

        TestCase.assertEquals("(53,31)",
            DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT.find("source\\package\\app.di(53,31): Some Log output")!!.groupValues[2]
        )

        TestCase.assertEquals("Some Log output",
            DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT.find("source\\package\\app.di(53,31): Some Log output")!!.groupValues[3]
        )


        TestCase.assertEquals("source\\package\\app.d",
            DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT.find("source\\package\\app.d:53 Some Log output")!!.groupValues[1]
        )

        TestCase.assertEquals("53",
            DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT.find("source\\package\\app.d:53 Some Log output")!!.groupValues[2]
        )

        TestCase.assertEquals("Some Log output",
            DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT.find("source\\package\\app.d:53 Some Log output")!!.groupValues[3]
        )
    }


    @Test
    @Throws(Exception::class)
    fun `test filtering dub output for source file`() {
        val line = "source\\config\\database.d(53,31):    blah blah blah, some other stuff"

        val filter = DubBuildSourceFileFilter(project)

        assertNoThrowable{filter.applyFilter(line, line.length)}
        TestCase.assertEquals("source\\config\\database.d",
            DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT.find(line)!!.groupValues[1]
        )
        TestCase.assertEquals("(53,31)",
            DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT.find(line)!!.groupValues[2]
        )
        TestCase.assertEquals("blah blah blah, some other stuff",
            DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT.find(line)!!.groupValues[3]
        )
    }

    /*
    * This test was added due to error report on Sentry.io
    * User got an IndexOutOfBoundsException for dub output that isn't expected
    */
    @Test
    @Throws(Exception::class)
    fun `test can handle unexpected input (issue #914)`() {
        val line = "00:53:21.770 2> -break-insert -f C:/my/project/source/app.d:7"

        val filter = DubBuildSourceFileFilter(project)

        assertNoThrowable{filter.applyFilter(line, line.length)}

        TestCase.assertNull(filter.applyFilter(line, line.length))
    }

    @Test
    @Throws(Exception::class)
    fun `test filtering dub output for linker error (issue #625)`() {
        val line = "source/app.d:21 _D3std9exception__T7bailOutHTC9ExceptionZQwFNaNfAyamMAxaZNn [0x10c0aa25a]"

        val filter = DubBuildSourceFileFilter(project)

        assertNoThrowable{filter.applyFilter(line, line.length)}
        TestCase.assertEquals("source/app.d",
            DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT.find(line)!!.groupValues[1]
        )
        TestCase.assertEquals("21",
            DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT.find(line)!!.groupValues[2]
        )
        TestCase.assertEquals("_D3std9exception__T7bailOutHTC9ExceptionZQwFNaNfAyamMAxaZNn [0x10c0aa25a]",
            DubBuildSourceFileFilter.D_SOURCE_PATH_FORMAT.find(line)!!.groupValues[3]
        )
    }

    @Test
    @Throws(Exception::class)
    fun `test filtering dub output without source file (no colon)`() {
        val line = "blah blah blah, some kind of output"

        val filter = DubBuildSourceFileFilter(project)

        val result = filter.applyFilter(line, line.length)

        TestCase.assertNull("shouldn't apply filter if no source found", result)
    }

    @Test
    @Throws(Exception::class)
    fun `test filtering dub output with some file path inside`() {
        val line = "Starting process 'command 'rdmd''. Working directory: /path/to/intellij/intellij-dlanguage/gen/io/github/intellij/dlanguage/psi Command: rdmd types_regen_script.d\n"

        val filter = DubBuildSourceFileFilter(project)

        val result = filter.applyFilter(line, line.length)

        TestCase.assertNull("shouldn't apply filter if no source found", result)
    }
}
