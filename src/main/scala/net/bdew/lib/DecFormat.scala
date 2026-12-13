package net.bdew.lib

import java.text.DecimalFormat

object DecFormat {
  // DecimalFormat is not thread-safe, and these helpers are used from both the
  // client render thread and server tick/tooltip code.
  private def threadLocal(pattern: String): ThreadLocal[DecimalFormat] =
    new ThreadLocal[DecimalFormat] {
      override def initialValue(): DecimalFormat = new DecimalFormat(pattern)
    }

  private val thousandsFmt = threadLocal("#,##0")
  private val dec2Fmt = threadLocal("#,##0.00")
  private val dec1Fmt = threadLocal("#,##0.0")

  private def fmt(f: ThreadLocal[DecimalFormat], x: Double): String =
    f.get().format(x).replace('\u00A0', ' ')

  def round(x: Double): String = fmt(thousandsFmt, x)
  def round(x: Float): String = fmt(thousandsFmt, x.toDouble)
  def round(x: Int): String = fmt(thousandsFmt, x.toDouble)

  def dec2(x: Double): String = fmt(dec2Fmt, x)
  def dec2(x: Float): String = fmt(dec2Fmt, x.toDouble)
  def dec2(x: Int): String = fmt(dec2Fmt, x.toDouble)

  def short(x: Double): String = {
    val a = Math.abs(x)
    if (a > 10) fmt(thousandsFmt, x) else if (a > 1) fmt(dec1Fmt, x) else fmt(dec2Fmt, x)
  }
  def short(x: Float): String = short(x.toDouble)
  def short(x: Int): String = short(x.toDouble)
}
