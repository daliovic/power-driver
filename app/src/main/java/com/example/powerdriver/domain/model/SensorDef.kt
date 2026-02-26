package com.example.powerdriver.domain.model

import com.github.eltonvs.obd.command.ObdCommand
import com.github.eltonvs.obd.command.control.ModuleVoltageCommand
import com.github.eltonvs.obd.command.control.TimingAdvanceCommand
import com.github.eltonvs.obd.command.engine.AbsoluteLoadCommand
import com.github.eltonvs.obd.command.engine.LoadCommand
import com.github.eltonvs.obd.command.engine.MassAirFlowCommand
import com.github.eltonvs.obd.command.engine.RPMCommand
import com.github.eltonvs.obd.command.engine.SpeedCommand
import com.github.eltonvs.obd.command.engine.ThrottlePositionCommand
import com.github.eltonvs.obd.command.fuel.FuelConsumptionRateCommand
import com.github.eltonvs.obd.command.fuel.FuelLevelCommand
import com.github.eltonvs.obd.command.pressure.BarometricPressureCommand
import com.github.eltonvs.obd.command.pressure.FuelPressureCommand
import com.github.eltonvs.obd.command.pressure.IntakeManifoldPressureCommand
import com.github.eltonvs.obd.command.temperature.AirIntakeTemperatureCommand
import com.github.eltonvs.obd.command.temperature.AmbientAirTemperatureCommand
import com.github.eltonvs.obd.command.temperature.EngineCoolantTemperatureCommand
import com.github.eltonvs.obd.command.temperature.OilTemperatureCommand

data class SensorDef(
    val pid: String,
    val name: String,
    val unit: String,
    val category: SensorCategory,
    val command: ObdCommand,
    val format: (Float) -> String = { "%.1f".format(it) },
)

enum class SensorCategory(val label: String) {
    ENGINE("Engine"),
    TEMPERATURE("Temperature"),
    PRESSURE("Pressure"),
    FUEL("Fuel"),
    OTHER("Other"),
}

val ALL_SENSORS: List<SensorDef> = listOf(
    // Engine
    SensorDef("0C", "RPM", "rpm", SensorCategory.ENGINE, RPMCommand()) { "%.0f".format(it) },
    SensorDef("0D", "Speed", "km/h", SensorCategory.ENGINE, SpeedCommand()) { "%.0f".format(it) },
    SensorDef("04", "Engine Load", "%", SensorCategory.ENGINE, LoadCommand()) { "%.1f".format(it) },
    SensorDef("11", "Throttle Position", "%", SensorCategory.ENGINE, ThrottlePositionCommand()) { "%.1f".format(it) },
    SensorDef("10", "Mass Air Flow", "g/s", SensorCategory.ENGINE, MassAirFlowCommand()) { "%.2f".format(it) },
    SensorDef("43", "Absolute Load", "%", SensorCategory.ENGINE, AbsoluteLoadCommand()) { "%.1f".format(it) },
    // Temperature
    SensorDef("05", "Coolant Temp", "°C", SensorCategory.TEMPERATURE, EngineCoolantTemperatureCommand()) { "%.0f".format(it) },
    SensorDef("5C", "Oil Temp", "°C", SensorCategory.TEMPERATURE, OilTemperatureCommand()) { "%.0f".format(it) },
    SensorDef("0F", "Intake Air Temp", "°C", SensorCategory.TEMPERATURE, AirIntakeTemperatureCommand()) { "%.0f".format(it) },
    SensorDef("46", "Ambient Air Temp", "°C", SensorCategory.TEMPERATURE, AmbientAirTemperatureCommand()) { "%.0f".format(it) },
    // Pressure
    SensorDef("0B", "Intake Manifold", "kPa", SensorCategory.PRESSURE, IntakeManifoldPressureCommand()) { "%.0f".format(it) },
    SensorDef("33", "Barometric", "kPa", SensorCategory.PRESSURE, BarometricPressureCommand()) { "%.0f".format(it) },
    SensorDef("0A", "Fuel Pressure", "kPa", SensorCategory.PRESSURE, FuelPressureCommand()) { "%.0f".format(it) },
    // Fuel
    SensorDef("2F", "Fuel Level", "%", SensorCategory.FUEL, FuelLevelCommand()) { "%.1f".format(it) },
    SensorDef("5E", "Fuel Rate", "L/h", SensorCategory.FUEL, FuelConsumptionRateCommand()) { "%.2f".format(it) },
    // Other
    SensorDef("0E", "Timing Advance", "°", SensorCategory.OTHER, TimingAdvanceCommand()) { "%.1f".format(it) },
    SensorDef("42", "Module Voltage", "V", SensorCategory.OTHER, ModuleVoltageCommand()) { "%.2f".format(it) },
)
